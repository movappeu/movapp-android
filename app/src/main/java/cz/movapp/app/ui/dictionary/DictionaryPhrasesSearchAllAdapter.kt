package cz.movapp.app.ui.dictionary

import android.content.Context
import cz.movapp.android.stripDiacritics
import cz.movapp.app.FavoritesViewModel
import cz.movapp.app.data.LanguagePair
import java.util.Locale

class DictionaryPhrasesSearchAllAdapter(
    private val context: Context,
    private val wholeDataset: List<DictionaryTranslationsData>,
    private val favoritesViewModel: FavoritesViewModel,
    private val languagePair: LanguagePair,
) : DictionaryPhraseSectionDetailAdapter(wholeDataset, favoritesViewModel, languagePair) {


    enum class LevDirection {
        UNSET, FROM, TO
    }

    fun search(
        constraint: String,
        isFavorites: Boolean = false,
        favoriteRows: Collection<String> = favoritesIds
    ) {
        val searchString = stripDiacritics(constraint.lowercase(Locale.getDefault()).trim())
        var result = if (searchString.isEmpty()) {
            wholeDataset
        } else {
            val filtered = mutableListOf<DictionaryTranslationsData>()
            wholeDataset
                .filter {
                    it.main_stripped.contains(searchString) or
                            it.source_stripped.contains(searchString)
                }
                .forEach { filtered.add(it) }

            filtered.sortedWith(firstFavoritesThenByLevenshteinThenRestComparator(constraint, favoriteRows))
        }

        if (isFavorites){
            result = result.filter { it.id in favoriteRows }
        }

        submitList(result)
    }

    fun setFavorites(favoriteRows: Collection<String>) {
        submitList(if (languagePair.isReversed) {
            wholeDataset.filter { it.id in favoriteRows }.sortedBy { it.source_stripped }
        } else {
            wholeDataset.filter { it.id in favoriteRows }.sortedBy { it.main_stripped }
        })
    }

    private fun firstFavoritesThenByLevenshteinThenRestComparator(constraint: String, favoriteRows: Collection<String>) =
        object : Comparator<DictionaryTranslationsData> {

            var direction: LevDirection = LevDirection.UNSET

            override fun compare(
                t1: DictionaryTranslationsData,
                t2: DictionaryTranslationsData
            ): Int {

                var levT1From = levenshteinDistance(constraint, t1.main_stripped)
                var levT2From = levenshteinDistance(constraint, t2.main_stripped)

                var levT1To = levenshteinDistance(constraint, t1.source_stripped)
                var levT2To = levenshteinDistance(constraint, t2.source_stripped)

                /**
                 * detect Levenshtein direction
                 * Levenshtein can not be used on both direction at the same time
                 * (because it says A > B and B > C but C < A)
                 *
                 * in order to detect direction we simply look at sum of lev. dist.
                 * of both strings and we select the smaller sum
                 */
                if (direction == LevDirection.UNSET) {
                    direction = if (levT1To + levT2To < levT1From + levT2From)
                        LevDirection.TO
                    else
                        LevDirection.FROM
                }

                /**
                 *  higher priority (-10000) for favorites
                 *  can not be done before setting lev. direction
                 */
                if (t1.id in favoriteRows) {
                    levT1From -= 10000
                    levT1To -= 10000
                }

                if (t2.id in favoriteRows) {
                    levT2From -= 10000
                    levT2To -= 10000
                }

                return if (direction == LevDirection.FROM)
                    levT1From - levT2From
                else
                    levT1To - levT2To
            }

            private fun costOfSubst(a: Char, b: Char): Int {
                if (a == b)
                    return 0
                return 1
            }


            /**
             * https://www.baeldung.com/java-levenshtein-distance
             */
            private fun levenshteinDistance(s1: String, s2: String): Int {
                val dp = Array(s1.length + 1) { IntArray(s2.length + 1) }

                for (i in 0..s1.length) {
                    for (j in 0..s2.length) {
                        if (i == 0) {
                            dp[i][j] = j
                        } else if (j == 0)
                            dp[i][j] = i
                        else
                            dp[i][j] = minOf(
                                dp[i - 1][j - 1] + costOfSubst(
                                    s1[i - 1].toChar(),
                                    s2[j - 1].toChar()
                                ),
                                dp[i - 1][j].toInt() + 1,
                                dp[i][j - 1].toInt() + 1
                            )
                    }
                }

                return dp[s1.length][s2.length]
            }
        }
}
