package com.delacrixmorgan.kingscup.data.card.model

import kingscup.composeapp.generated.resources.Res
import kingscup.composeapp.generated.resources.rules_beLikeBillyDescription
import kingscup.composeapp.generated.resources.rules_beLikeBillyEmoji
import kingscup.composeapp.generated.resources.rules_beLikeBillyLabel
import kingscup.composeapp.generated.resources.rules_iWillTellYouWhatDescription
import kingscup.composeapp.generated.resources.rules_iWillTellYouWhatEmoji
import kingscup.composeapp.generated.resources.rules_iWillTellYouWhatLabel
import kingscup.composeapp.generated.resources.rules_lastOneLaughingDescription
import kingscup.composeapp.generated.resources.rules_lastOneLaughingEmoji
import kingscup.composeapp.generated.resources.rules_lastOneLaughingLabel
import kingscup.composeapp.generated.resources.rules_leftHandDescription
import kingscup.composeapp.generated.resources.rules_leftHandEmoji
import kingscup.composeapp.generated.resources.rules_leftHandLabel
import kingscup.composeapp.generated.resources.rules_noFirstNamesDescription
import kingscup.composeapp.generated.resources.rules_noFirstNamesEmoji
import kingscup.composeapp.generated.resources.rules_noFirstNamesLabel
import kingscup.composeapp.generated.resources.rules_noPhonesDescription
import kingscup.composeapp.generated.resources.rules_noPhonesEmoji
import kingscup.composeapp.generated.resources.rules_noPhonesLabel
import kingscup.composeapp.generated.resources.rules_noPointingDescription
import kingscup.composeapp.generated.resources.rules_noPointingEmoji
import kingscup.composeapp.generated.resources.rules_noPointingLabel
import kingscup.composeapp.generated.resources.rules_noSwearingDescription
import kingscup.composeapp.generated.resources.rules_noSwearingEmoji
import kingscup.composeapp.generated.resources.rules_noSwearingLabel
import kingscup.composeapp.generated.resources.rules_photographerDescription
import kingscup.composeapp.generated.resources.rules_photographerEmoji
import kingscup.composeapp.generated.resources.rules_photographerLabel
import kingscup.composeapp.generated.resources.rules_tRexArmsDescription
import kingscup.composeapp.generated.resources.rules_tRexArmsEmoji
import kingscup.composeapp.generated.resources.rules_tRexArmsLabel
import kingscup.composeapp.generated.resources.rules_toiletDescription
import kingscup.composeapp.generated.resources.rules_toiletEmoji
import kingscup.composeapp.generated.resources.rules_toiletLabel
import kingscup.composeapp.generated.resources.rules_vikingDescription
import kingscup.composeapp.generated.resources.rules_vikingEmoji
import kingscup.composeapp.generated.resources.rules_vikingLabel

object Joker {

    data object Viking : BuiltInRule(
        id = "Viking",
        emoji = Res.string.rules_vikingEmoji,
        label = Res.string.rules_vikingLabel,
        description = Res.string.rules_vikingDescription
    )

    data object NoFirstNames : BuiltInRule(
        id = "NoFirstNames",
        emoji = Res.string.rules_noFirstNamesEmoji,
        label = Res.string.rules_noFirstNamesLabel,
        description = Res.string.rules_noFirstNamesDescription
    )

    data object NoPointing : BuiltInRule(
        id = "NoPointing",
        emoji = Res.string.rules_noPointingEmoji,
        label = Res.string.rules_noPointingLabel,
        description = Res.string.rules_noPointingDescription
    )

    data object TRexArms : BuiltInRule(
        id = "TRexArms",
        emoji = Res.string.rules_tRexArmsEmoji,
        label = Res.string.rules_tRexArmsLabel,
        description = Res.string.rules_tRexArmsDescription
    )

    data object BeLikeBilly : BuiltInRule(
        id = "BeLikeBilly",
        emoji = Res.string.rules_beLikeBillyEmoji,
        label = Res.string.rules_beLikeBillyLabel,
        description = Res.string.rules_beLikeBillyDescription
    )

    data object IWillTellYouWhat : BuiltInRule(
        id = "IWillTellYouWhat",
        emoji = Res.string.rules_iWillTellYouWhatEmoji,
        label = Res.string.rules_iWillTellYouWhatLabel,
        description = Res.string.rules_iWillTellYouWhatDescription
    )

    data object NoPhones : BuiltInRule(
        id = "NoPhones",
        emoji = Res.string.rules_noPhonesEmoji,
        label = Res.string.rules_noPhonesLabel,
        description = Res.string.rules_noPhonesDescription
    )

    data object NoSwearing : BuiltInRule(
        id = "NoSwearing",
        emoji = Res.string.rules_noSwearingEmoji,
        label = Res.string.rules_noSwearingLabel,
        description = Res.string.rules_noSwearingDescription
    )

    data object Photographer : BuiltInRule(
        id = "Photographer",
        emoji = Res.string.rules_photographerEmoji,
        label = Res.string.rules_photographerLabel,
        description = Res.string.rules_photographerDescription
    )

    data object LastOneLaughing : BuiltInRule(
        id = "LastOneLaughing",
        emoji = Res.string.rules_lastOneLaughingEmoji,
        label = Res.string.rules_lastOneLaughingLabel,
        description = Res.string.rules_lastOneLaughingDescription
    )

    data object LeftHand : BuiltInRule(
        id = "LeftHand",
        emoji = Res.string.rules_leftHandEmoji,
        label = Res.string.rules_leftHandLabel,
        description = Res.string.rules_leftHandDescription
    )

    data object Toilet : BuiltInRule(
        id = "Toilet",
        emoji = Res.string.rules_toiletEmoji,
        label = Res.string.rules_toiletLabel,
        description = Res.string.rules_toiletDescription
    )
}