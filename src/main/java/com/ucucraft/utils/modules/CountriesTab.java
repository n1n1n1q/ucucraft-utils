package com.ucucraft.utils.modules;

import com.ucucraft.countries.api.CountriesAPI;
import com.ucucraft.countries.api.CountriesProvider;
import com.ucucraft.countries.api.CountryView;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.entity.Player;

import java.util.Locale;

/**
 * What the tab list shows from Countries: the player's country, the colour of their social rating
 * tier and whether they are away. Only loaded while Countries is enabled.
 */
final class CountriesTab {

    private final CountriesAPI api;
    private boolean oldApi;

    private CountriesTab(CountriesAPI api) {
        this.api = api;
    }

    /** The Countries API, or null when Countries is not running. */
    static CountriesTab find() {
        CountriesAPI api = CountriesProvider.get();
        return api == null ? null : new CountriesTab(api);
    }

    /** The player's country name, or null without one. */
    String country(Player player) {
        return api.getCountryOf(player).map(CountryView::name).orElse(null);
    }

    /** The colour of the player's rating tier, or null when ratings give none. */
    TextColor ratingColour(Player player) {
        if (oldApi) return null;
        try {
            return parse(api.getRatingColor(player.getUniqueId()));
        } catch (LinkageError e) {
            // A Countries build from before getRatingColor: names stay uncoloured.
            oldApi = true;
            return null;
        }
    }

    boolean afk(Player player) {
        return api.isAfk(player);
    }

    /** A colour name such as {@code dark_red} or a {@code #rrggbb} value; null for anything else. */
    static TextColor parse(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String value = raw.trim();
        if (value.startsWith("#")) return TextColor.fromHexString(value);
        return NamedTextColor.NAMES.value(value.toLowerCase(Locale.ROOT).replace("grey", "gray"));
    }
}
