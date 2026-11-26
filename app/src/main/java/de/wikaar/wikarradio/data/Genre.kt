package de.wikaar.wikarradio.data

import androidx.annotation.StringRes
import de.wikaar.wikarradio.R

/** Genre filter for the catalog; [tag] is the Radio Browser tag (partial match: "rock" also finds "classic rock"). */
enum class Genre(val tag: String, @StringRes val label: Int) {
    POP("pop", R.string.genre_pop),
    ROCK("rock", R.string.genre_rock),
    NEWS("news", R.string.genre_news),
    DANCE("dance", R.string.genre_dance),
    ELECTRONIC("electronic", R.string.genre_electronic),
    JAZZ("jazz", R.string.genre_jazz),
    CLASSICAL("classical", R.string.genre_classical),
    OLDIES("oldies", R.string.genre_oldies),
    CHILLOUT("chillout", R.string.genre_chillout),
    HIPHOP("hip hop", R.string.genre_hiphop),
    TALK("talk", R.string.genre_talk),
    FOLK("folk", R.string.genre_folk);

    companion object {
        fun fromTag(tag: String?): Genre? = entries.firstOrNull { it.tag == tag }
    }
}
