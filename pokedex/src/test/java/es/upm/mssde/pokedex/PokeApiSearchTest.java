package es.upm.mssde.pokedex;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class PokeApiSearchTest {

    @Test
    public void toSlugMatchesApiNamesWithTypedNames() {
        assertEquals("mr-mime", PokeAPI.toSlug("Mr Mime"));
        assertEquals("mr-mime", PokeAPI.toSlug("  mr-mime "));
        assertEquals("charizard-mega-x", PokeAPI.toSlug("Charizard Mega  X"));
    }
}
