package com.delacrixmorgan.kingscup.data.card.model

val jokerRules: List<BuiltInRule>
    get() = listOf(
        Joker.Viking,
        Joker.NoFirstNames,
        Joker.NoPointing,
        Joker.TRexArms,
        Joker.BeLikeBilly,
        Joker.IWillTellYouWhat,
        Joker.NoPhones,
        Joker.NoSwearing,
        Joker.Photographer,
        Joker.LastOneLaughing,
        Joker.LeftHand,
        Joker.Toilet
    )

/** Rules that no card has in Classic, ready to swap in. */
val spareRules: List<BuiltInRule>
    get() = listOf(
        Normal.Floor,
        Normal.MakeARule,
        Normal.Rhyme,
        Normal.Countdown,
        Normal.SwapCups,
        Normal.TellAJoke,
    )

/** Every rule that comes with the app. */
val builtInRules: List<BuiltInRule> by lazy {
    Card.RankType.entries.mapNotNull { it.defaultRule() } +
        spareRules +
        jokerRules
}
