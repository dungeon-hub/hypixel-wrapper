package net.dungeonhub.hypixel.entities.inventory.items.id

import net.dungeonhub.hypixel.entities.inventory.items.SkyblockItem
import net.dungeonhub.hypixel.entities.skyblock.pet.PetItem

//TODO maybe remove the ones that are unobtainable? -> pretty easy to do through a separate class?
enum class KnownPetItem(
    override val apiName: String,
    override val itemClass: ((SkyblockItem) -> SkyblockItem),
    displayName: String? = null
) : KnownSkyblockItemId, PetItem {
    //Exp Boosts
    AllSkillsExpCommon("PET_ITEM_ALL_SKILLS_BOOST_COMMON"),
    AllSkillsExpEpic("PET_ITEM_ALL_SKILLS_BOOST_EPIC"),
    AllSkillsExpLegendary("PET_ITEM_ALL_SKILLS_BOOST_LEGENDARY"),
    AllSkillsExpRare("PET_ITEM_ALL_SKILLS_BOOST_RARE"),
    AllSkillsExpSuperBoost("ALL_SKILLS_SUPER_BOOST"),
    AllSkillsExpUncommon("PET_ITEM_ALL_SKILLS_BOOST_UNCOMMON"),
    CombatExpCommon("PET_ITEM_COMBAT_SKILL_BOOST_COMMON"),
    CombatExpEpic("PET_ITEM_COMBAT_SKILL_BOOST_EPIC"),
    CombatExpLegendary("PET_ITEM_COMBAT_SKILL_BOOST_LEGENDARY"),
    CombatExpRare("PET_ITEM_COMBAT_SKILL_BOOST_RARE"),
    CombatExpUncommon("PET_ITEM_COMBAT_SKILL_BOOST_UNCOMMON"),
    FarmingExpCommon("PET_ITEM_FARMING_SKILL_BOOST_COMMON"),
    FarmingExpEpic("PET_ITEM_FARMING_SKILL_BOOST_EPIC"),
    FarmingExpLegendary("PET_ITEM_FARMING_SKILL_BOOST_LEGENDARY"),
    FarmingExpRare("PET_ITEM_FARMING_SKILL_BOOST_RARE"),
    FarmingExpUncommon("PET_ITEM_FARMING_SKILL_BOOST_UNCOMMON"),
    FishingExpCommon("PET_ITEM_FISHING_SKILL_BOOST_COMMON"),
    FishingExpEpic("PET_ITEM_FISHING_SKILL_BOOST_EPIC"),
    FishingExpLegendary("PET_ITEM_FISHING_SKILL_BOOST_LEGENDARY"),
    FishingExpRare("PET_ITEM_FISHING_SKILL_BOOST_RARE"),
    FishingExpUncommon("PET_ITEM_FISHING_SKILL_BOOST_UNCOMMON"),
    ForagingExpCommon("PET_ITEM_FORAGING_SKILL_BOOST_COMMON"),
    ForagingExpEpic("PET_ITEM_FORAGING_SKILL_BOOST_EPIC"),
    ForagingExpLegendary("PET_ITEM_FORAGING_SKILL_BOOST_LEGENDARY"),
    ForagingExpRare("PET_ITEM_FORAGING_SKILL_BOOST_RARE"),
    ForagingExpUncommon("PET_ITEM_FORAGING_SKILL_BOOST_UNCOMMON"),
    MiningExpCommon("PET_ITEM_MINING_SKILL_BOOST_COMMON"),
    MiningExpEpic("PET_ITEM_MINING_SKILL_BOOST_EPIC"),
    MiningExpLegendary("PET_ITEM_MINING_SKILL_BOOST_LEGENDARY"),
    MiningExpRare("PET_ITEM_MINING_SKILL_BOOST_RARE"),
    MiningExpUncommon("PET_ITEM_MINING_SKILL_BOOST_UNCOMMON"),

    //Stats Items
    AntiqueRemedies("ANTIQUE_REMEDIES"),
    BarrelOfRiches("BARREL_OF_RICHES"),
    BejeweledCollar("BEJEWELED_COLLAR"),
    BigTeethCommon("PET_ITEM_BIG_TEETH_COMMON"),
    BigTeethEpic("PET_ITEM_BIG_TEETH_EPIC"),
    BigTeethLegendary("PET_ITEM_BIG_TEETH_LEGENDARY"),
    BigTeethRare("PET_ITEM_BIG_TEETH_RARE"),
    BigTeethUncommon("PET_ITEM_BIG_TEETH_UNCOMMON"),
    BiggerTeeth("BIGGER_TEETH"),
    BrownBandana("BROWN_BANDANA"),
    BurntTexts("BURNT_TEXTS"),
    Contraband("CONTRABAND"),
    CretanUrn("CRETAN_URN"),
    CrochetTigerPlushie("CROCHET_TIGER_PLUSHIE"),
    EdibleSeaweed("EDIBLE_SEAWEED"),
    GiantFrogTreat("GIANT_FROG_TREAT"),
    GoldClaws("GOLD_CLAWS"),
    GreenBandana("GREEN_BANDANA"),
    Grungle("GRUNGLE"),
    GuardianSpiritStone("GUARDIAN_SPIRIT_STONE"),
    HardenedScalesCommon("PET_ITEM_HARDENED_SCALES_COMMON"),
    HardenedScalesEpic("PET_ITEM_HARDENED_SCALES_EPIC"),
    HardenedScalesLegendary("PET_ITEM_HARDENED_SCALES_LEGENDARY"),
    HardenedScalesRare("PET_ITEM_HARDENED_SCALES_RARE"),
    HardenedScalesUncommon("PET_ITEM_HARDENED_SCALES_UNCOMMON"),
    HephaestusPlushie("HEPHAESTUS_PLUSHIE"),
    HephaestusRelic("HEPHAESTUS_RELIC"),
    HephaestusRemedies("HEPHAESTUS_REMEDIES"),
    HephaestusShelmet("HEPHAESTUS_SHELMET"),
    HephaestusSouvenir("HEPHAESTUS_SOUVENIR"),
    HephaestusUrn("HEPHAESTUS_URN"),
    IronClawsCommon("PET_ITEM_IRON_CLAWS_COMMON"),
    IronClawsEpic("PET_ITEM_IRON_CLAWS_EPIC"),
    IronClawsLegendary("PET_ITEM_IRON_CLAWS_LEGENDARY"),
    IronClawsRare("PET_ITEM_IRON_CLAWS_RARE"),
    IronClawsUncommon("PET_ITEM_IRON_CLAWS_UNCOMMON"),
    LargeFrogTreat("LARGE_FROG_TREAT"),
    LotusCrown("LOTUS_CROWN"),
    LuckyClover("PET_ITEM_LUCKY_CLOVER"),
    MediumFrogTreat("MEDIUM_FROG_TREAT"),
    MinosRelic("MINOS_RELIC"),
    OreLaser("ORE_LASER"),
    PoignantLuckyClover("POIGNANT_LUCKY_CLOVER"),
    QuickClaw("PET_ITEM_QUICK_CLAW"),
    ReaperGem("REAPER_GEM"),
    ReinforcedScales("REINFORCED_SCALES"),
    SerratedClaws("SERRATED_CLAWS"),
    SharpenedClawsCommon("PET_ITEM_SHARPENED_CLAWS_COMMON"),
    SharpenedClawsEpic("PET_ITEM_SHARPENED_CLAWS_EPIC"),
    SharpenedClawsLegendary("PET_ITEM_SHARPENED_CLAWS_LEGENDARY"),
    SharpenedClawsRare("PET_ITEM_SHARPENED_CLAWS_RARE"),
    SharpenedClawsUncommon("PET_ITEM_SHARPENED_CLAWS_UNCOMMON"),
    SmallFrogTreat("SMALL_FROG_TREAT"),
    SpookyCupcake("PET_ITEM_SPOOKY_CUPCAKE"),
    Textbook("PET_ITEM_TEXTBOOK"),
    TitaniumMinecart("PET_ITEM_TITANIUM_MINECART"),
    UnalloyedSpeed("UNALLOYED_SPEED"),
    WashedUpSouvenir("WASHED_UP_SOUVENIR"),
    YellowBandana("YELLOW_BANDANA"),

    //Perk Items
    Bubblegum("PET_ITEM_BUBBLEGUM"),
    DwarfTurtleShelmet("DWARF_TURTLE_SHELMET"),
    EndlessBushel("ENDLESS_BUSHEL"),
    ExpShare("PET_ITEM_EXP_SHARE"),
    TierBoost("PET_ITEM_TIER_BOOST"),

    //Pet specific
    DeadCatFood("DEAD_CAT_FOOD"),
    FlyingPig("PET_ITEM_FLYING_PIG"),
    FourEyedFish("FOUR_EYED_FISH"),
    GiantDolphinCharm("GIANT_DOLPHIN_CHARM"),
    GrandmasKnittingNeedle("GRANDMAS_KNITTING_NEEDLE"),
    LargeDolphinCharm("LARGE_DOLPHIN_CHARM"),
    MagicForPetsInAHurry("MAGIC_FOR_PETS"),
    MassiveDolphinCharm("MASSIVE_DOLPHIN_CHARM"),
    MiningOffCamera("MINING_OFF_CAMERA"),
    PetSaddle("PET_ITEM_SADDLE"),
    RedstoneRepulsor("REDSTONE_REPULSOR"),
    RubberSnorkel("RUBBER_SNORKEL"),
    SmallDolphinCharm("SMALL_DOLPHIN_CHARM"),
    SnakeEyes("SNAKE_EYES"),
    WindingIvy("WINDING_IVY"),

    //Mythic upgrade - TODO: are those even present in the pet data?
    BlackWoolenYarn("BLACK_WOOLEN_YARN"),
    EndermanCortexRewriter("ENDERMAN_CORTEX_REWRITER"),
    FakeNeuroscienceDegree("FAKE_NEUROSCIENCE_DEGREE"),
    GuardianLuckyBlock("GUARDIAN_LUCKY_BLOCK"),
    Jerry3DGlasses("PET_ITEM_TOY_JERRY"),
    MagicTopHat("MAGIC_TOP_HAT"),
    MixedMiteGel("MIXED_MITE_GEL"),
    PureMithrilGem("PET_ITEM_PURE_MITHRIL_GEM"),
    RadioactiveVial("RADIOACTIVE_VIAL"),
    RatJetpack("RAT_JETPACK"),
    ScuttlerShell("SCUTTLER_SHELL"),
    VampireFang("PET_ITEM_VAMPIRE_FANG"),

    //Cosmetic
    UncommonPartyHat("UNCOMMON_PARTY_HAT");

    constructor(apiName: String) : this(apiName, { it })

    val displayName = displayName ?: name.replace(Regex("([A-Z])"), " $1").trim()

    class UnknownPetItem(override val apiName: String) : PetItem

    companion object {
        fun fromApiName(apiName: String): PetItem {
            return KnownPetItem.entries.firstOrNull { it.apiName == apiName }
                ?: UnknownPetItem(apiName)
        }
    }
}