package es.upm.mssde.pokedex.fragment;

import androidx.fragment.app.Fragment;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SearchView;
import androidx.core.view.MenuHost;
import androidx.core.view.MenuProvider;
import androidx.lifecycle.Lifecycle;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;

import es.upm.mssde.pokedex.ChangeLogActivity;
import es.upm.mssde.pokedex.PokemonActivity;
import es.upm.mssde.pokedex.PokedexListAdapter;
import es.upm.mssde.pokedex.R;
import es.upm.mssde.pokedex.models.PokemonResult;

public class PokedexFragment extends Fragment implements View.OnClickListener, PokedexListAdapter.OnPokemonClickListener, MenuProvider {
    private RecyclerView recyclerView;
    private PokedexListAdapter pokedexListAdapter;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_pokemon_recyclerview, container, false);
        recyclerView = view.findViewById(R.id.recyclerViewFragment);
        pokedexListAdapter = new PokedexListAdapter(this, this::showLoadError);
        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        MenuHost menuHost = requireActivity();
        menuHost.addMenuProvider(this, getViewLifecycleOwner(), Lifecycle.State.RESUMED);

        recyclerView.setAdapter(pokedexListAdapter);
        recyclerView.setHasFixedSize(true);
        GridLayoutManager layoutManager = new GridLayoutManager(getActivity(), 3);
        recyclerView.setLayoutManager(layoutManager);
        recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                super.onScrolled(recyclerView, dx, dy);

                if (dy > 0) {
                    int totalItemCount = layoutManager.getItemCount();
                    int visibleItemCount = layoutManager.getChildCount();
                    int pastVisibleItems = layoutManager.findFirstVisibleItemPosition();

                    if ((visibleItemCount + pastVisibleItems) >= totalItemCount) {
                        pokedexListAdapter.refreshPokemonData();
                    }
                }
            }
        });

        pokedexListAdapter.refreshPokemonData();
        pokedexListAdapter.loadAllPokemonNames();
    }

    @Override
    public void onCreateMenu(@NonNull Menu menu, @NonNull MenuInflater menuInflater) {
        // Inflate the menu; this adds items to the action bar if it is present.
        menuInflater.inflate(R.menu.search_menu, menu);
        menuInflater.inflate(R.menu.nav_menu, menu);

        // Get the menu item.
        MenuItem searchItem = menu.findItem(R.id.actionSearch);

        // Get the SearchView and set the searchable configuration.
        SearchView searchView = (SearchView) searchItem.getActionView();

        // Set the listener for query text changes.
        if (searchView == null) {
            return;
        }
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                Log.d("PokedexFragment", "onQueryTextSubmit: " + query);
                return false;
            }

            @Override
            public boolean onQueryTextChange(String query) {
                // Filter the RecyclerView.
                filter(query);
                return false;
            }
        });

        searchItem.setOnActionExpandListener(new MenuItem.OnActionExpandListener() {
            @Override
            public boolean onMenuItemActionExpand(@NonNull MenuItem item) {
                Log.d("PokedexFragment", "onMenuItemActionExpand");
                return true;
            }

            @Override
            public boolean onMenuItemActionCollapse(@NonNull MenuItem item) {
                pokedexListAdapter.unfilter();
                Log.d("PokedexFragment", "onMenuItemActionCollapse");
                return true;
            }
        });
    }

    @Override
    public boolean onMenuItemSelected(@NonNull MenuItem menuItem) {
        int id = menuItem.getItemId();

        if (id == R.id.nav_changelog) {
            Intent intent = new Intent(getActivity(), ChangeLogActivity.class);
            startActivity(intent);
            return true;
        }

        if (id == R.id.actionCoffee) {
            if (getActivity() != null) ChangeLogActivity.openBuyMeACoffee(getActivity());
            return true;
        }

        return false;
    }

    private void filter(String query) {
        if (query.trim().isEmpty()) {
            pokedexListAdapter.unfilter();
            return;
        }
        ArrayList<PokemonResult> results = pokedexListAdapter.searchAll(query);
        pokedexListAdapter.filterList(results);
        if (results.isEmpty()) {
            Toast.makeText(getActivity(), "No pokémon found...", Toast.LENGTH_SHORT).show();
        }
    }

    private void showLoadError() {
        View view = getView();
        if (view == null) {
            return;
        }
        Snackbar.make(view, R.string.pokedex_load_error, Snackbar.LENGTH_INDEFINITE)
                .setAction(R.string.poke_retry, v -> pokedexListAdapter.refreshPokemonData())
                .show();
    }

    @Override
    public void onClick(View v) {
        int i = v.getId();
        Log.d("Pokedex Fragment", "onClick: " + i);
    }

    @Override
    public void onPokemonClick(int position) {
        ArrayList<PokemonResult> poke_list_new = pokedexListAdapter.getData();
        PokemonResult pokemon = poke_list_new.get(position);

        Log.d("poke_click", pokemon.getName() + " " + pokemon.getNum());

        Intent intent = new Intent(getActivity(), PokemonActivity.class);
        intent.putExtra("pokemon", pokemon);
        startActivity(intent);
    }
}
