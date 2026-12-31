package es.upm.mssde.pokedex;

import java.util.ArrayList;

import es.upm.mssde.pokedex.models.PokemonResult;

public interface MyObserver {
    void onPokemonsDataChanged(ArrayList<PokemonResult> pokemon_list);

    void onPokemonsDataFailed();
}