package net.dungeonhub.hypixel.entities.inventory.items.id

import net.dungeonhub.hypixel.entities.inventory.items.Deployable
import net.dungeonhub.hypixel.entities.inventory.items.SkyblockItem
import net.dungeonhub.hypixel.entities.inventory.items.special.HuntingDeployable
import net.dungeonhub.hypixel.entities.inventory.items.special.PowerOrb

enum class DeployableItemId(override val apiName: String, override val itemClass: ((SkyblockItem) -> SkyblockItem)) :
    KnownSkyblockItemId {
    AlertFlare("ALERT_FLARE", { Deployable(it.raw) }),
    GlaciteLantern("GLACITE_LANTERN", { Deployable(it.raw) }),
    LargePocketBlackHole("LARGE_POCKET_BLACK_HOLE", { HuntingDeployable(it.raw) }),
    ManaFluxPowerOrb("MANA_FLUX_POWER_ORB", { PowerOrb(it.raw) }),
    MediumPocketBlackHole("MEDIUM_POCKET_BLACK_HOLE", { HuntingDeployable(it.raw) }),
    MithrilLantern("MITHRIL_LANTERN", { Deployable(it.raw) }),
    OverfluxPowerOrb("OVERFLUX_POWER_ORB", { PowerOrb(it.raw) }),
    PlasmafluxPowerOrb("PLASMAFLUX_POWER_ORB", { PowerOrb(it.raw) }),
    RadiantPowerOrb("RADIANT_POWER_ORB", { PowerOrb(it.raw) }),
    SOSFlare("SOS_FLARE", { Deployable(it.raw) }),
    SmallPocketBlackHole("SMALL_POCKET_BLACK_HOLE", { HuntingDeployable(it.raw) }),
    TitaniumLantern("TITANIUM_LANTERN", { Deployable(it.raw) }),
    Umberella("UMBERELLA", { Deployable(it.raw) }),
    WarningFlare("WARNING_FLARE", { Deployable(it.raw) }),
    WillOWisp("WILL_O_WISP", { Deployable(it.raw) }),
}