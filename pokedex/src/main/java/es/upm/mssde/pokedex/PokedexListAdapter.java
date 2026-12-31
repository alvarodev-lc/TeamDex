package es.upm.mssde.pokedex;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.squareup.picasso.Picasso;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import es.upm.mssde.pokedex.models.PokemonResult;

public class PokedexListAdapter extends RecyclerView.Adapter<PokedexListAdapter.ViewHolder> implements MyObserver {

    private static final ExecutorService COLOR_EXECUTOR = Executors.newFixedThreadPool(4);

    public final ArrayList<PokemonResult> data;
    public final ArrayList<PokemonResult> unfilteredData;
    private final OnPokemonClickListener onPokemonClickListener;
    private final PokeAPI pokeAPI;
    // Written from the color threads, read from the main thread.
    private final Map<Integer, Integer> colorCache = new ConcurrentHashMap<>();
    public final int POKEMON_MAX_RESULTS = 100;
    private final Runnable onLoadFailed;
    private boolean filtered;

    public PokedexListAdapter(OnPokemonClickListener onPokemonClickListener, Runnable onLoadFailed) {
        data = new ArrayList<>();
        unfilteredData = new ArrayList<>();
        pokeAPI = new PokeAPI();
        this.onPokemonClickListener = onPokemonClickListener;
        this.onLoadFailed = onLoadFailed;
        pokeAPI.addObserver(this);
        pokeAPI.setPokemonMaxResults(POKEMON_MAX_RESULTS);
    }

    public void unfilter() {
        if (!filtered) {
            return;
        }
        filtered = false;
        replaceData(unfilteredData);
    }

    public void refreshPokemonData() {
        // Scrolling through search results must not load more of the full list.
        if (!filtered) {
            pokeAPI.loadNextPage();
        }
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType){
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.pokemon_item, parent,false);
        return new ViewHolder(view, onPokemonClickListener);
    }

    @Override
    public void onBindViewHolder (ViewHolder holder, int position){
        PokemonResult poke = data.get(position);
        holder.poke_name.setText(poke.getName());
        int poke_num = poke.getNum();
        String poke_num_str = "#" + String.format(Locale.getDefault(), "%03d", poke_num);
        holder.poke_num.setText(poke_num_str);

        String spriteUrl = PokeApiClient.spriteUrl(poke_num);
        Picasso.get().load(spriteUrl).into(holder.poke_image);

        Integer cachedColor = colorCache.get(poke_num);
        if (cachedColor != null) {
            holder.cardView.setCardBackgroundColor(cachedColor);
        } else {
            holder.cardView.setCardBackgroundColor(Color.LTGRAY);
            COLOR_EXECUTOR.execute(() -> {
                try {
                    Bitmap bitmap = Picasso.get().load(spriteUrl).get();
                    int color = getDominantColor(bitmap);
                    int mutedColor = Color.argb(
                            (int) (Color.alpha(color) * 0.9),
                            brighten(Color.red(color)),
                            brighten(Color.green(color)),
                            brighten(Color.blue(color))
                    );
                    colorCache.put(poke_num, mutedColor);
                    holder.cardView.post(() -> {
                        int current = holder.getBindingAdapterPosition();
                        if (current != RecyclerView.NO_POSITION && data.get(current).getNum() == poke_num) {
                            holder.cardView.setCardBackgroundColor(mutedColor);
                        }
                    });
                } catch (Exception e) {
                    Log.e("Error", e.getMessage() != null ? e.getMessage() : "Unknown error");
                }
            });
        }
    }

    // Color.argb does not clamp: a channel over 255 would spill into the next one.
    private static int brighten(int channel) {
        return Math.min(255, (int) (channel * 1.1 + 20));
    }

    public static int getDominantColor(Bitmap bitmap) {
        if (bitmap == null) {
            return Color.TRANSPARENT;
        }
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        int size = width * height;
        int[] pixels = new int[size];
        //Bitmap bitmap2 = bitmap.copy(Bitmap.Config.ARGB_4444, false);
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height);
        int color;
        int r = 0;
        int g = 0;
        int b = 0;
        int a;
        int count = 0;
        for (int pixel : pixels) {
            color = pixel;
            a = Color.alpha(color);
            if (a > 0) {
                r += Color.red(color);
                g += Color.green(color);
                b += Color.blue(color);
                count++;
            }
        }
        if (count == 0) {
            return Color.TRANSPARENT;
        }
        r /= count;
        g /= count;
        b /= count;
        r = (r << 16) & 0x00FF0000;
        g = (g << 8) & 0x0000FF00;
        b = b & 0x000000FF;
        color = 0xFF000000 | r | g | b;
        return color;
    }

    @Override
    public int getItemCount() {
        return data.size();
    }

    public void filterList(ArrayList<PokemonResult> filteredList) {
        filtered = true;
        replaceData(filteredList);
    }

    private void replaceData(List<PokemonResult> newData) {
        int previousSize = data.size();
        data.clear();
        data.addAll(newData);
        if (previousSize > 0) {
            notifyItemRangeRemoved(0, previousSize);
        }
        notifyItemRangeInserted(0, newData.size());
    }

    @Override
    public void onPokemonsDataChanged(ArrayList<PokemonResult> pokemon_list) {
        int previousUnfilteredSize = unfilteredData.size();
        int newItemsCount = pokemon_list.size() - previousUnfilteredSize;
        if (newItemsCount <= 0) return;

        List<PokemonResult> newItems = pokemon_list.subList(previousUnfilteredSize, pokemon_list.size());
        unfilteredData.addAll(newItems);

        // Only append to visible data when not currently filtering
        if (!filtered) {
            data.addAll(newItems);
            notifyItemRangeInserted(previousUnfilteredSize, newItemsCount);
        }
        Log.d("POKEMON_LIST_ADAPTER", "onPokemonsDataChanged");
    }

    @Override
    public void onPokemonsDataFailed() {
        onLoadFailed.run();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder implements View.OnClickListener{
        public final CardView cardView;
        public final TextView poke_num;
        private final ImageView poke_image;
        private final TextView poke_name;
        private final OnPokemonClickListener onPokemonClickListener;


        public ViewHolder(View v, OnPokemonClickListener onPokemonClickListener) {
            super(v);
            cardView = v.findViewById(R.id.poke_card_view);
            poke_num = v.findViewById(R.id.poke_num);
            poke_image = v.findViewById(R.id.poke_image);
            poke_name = v.findViewById(R.id.poke_name);
            this.onPokemonClickListener = onPokemonClickListener;

            v.setOnClickListener(this);

        }

        @Override
        public void onClick(View v) {
            int position = getBindingAdapterPosition();
            if (position != RecyclerView.NO_POSITION) {
                onPokemonClickListener.onPokemonClick(position);
            }
        }
    }

    public interface OnPokemonClickListener{
        void onPokemonClick(int position);
    }

    public void loadAllPokemonNames() {
        pokeAPI.loadAllPokemonNames();
    }

    public ArrayList<PokemonResult> searchAll(String query) {
        if (pokeAPI.isAllNamesLoaded()) {
            return pokeAPI.searchByName(query);
        }
        // Names still loading (or the request failed) — ask again and fall back to local filter
        pokeAPI.loadAllPokemonNames();
        String slugQuery = PokeAPI.toSlug(query);
        ArrayList<PokemonResult> results = new ArrayList<>();
        for (PokemonResult p : unfilteredData) {
            if (PokeAPI.toSlug(p.getName()).contains(slugQuery)) {
                results.add(p);
            }
        }
        return results;
    }

    public ArrayList<PokemonResult> getData() {
        return data;
    }

}