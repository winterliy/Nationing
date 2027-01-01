package winterliy.nationing

import org.bukkit.command.*
import org.bukkit.entity.Player
import org.bukkit.plugin.java.JavaPlugin
import org.bukkit.event.*
import org.bukkit.event.block.*
import org.bukkit.Location
import java.util.UUID

class Nationing : JavaPlugin(), Listener {
    override fun onEnable() = server.pluginManager.registerEvents(this, this)

    private fun nation(id: UUID) = config.getString("citizens.$id")
    private fun chunk(l: Location) = "land.${l.world.uid}.${l.blockX shr 4}_${l.blockZ shr 4}"
    private fun valid(s: String) = Regex("[가-힣A-Za-z0-9_-]{1,24}").matches(s)
    private fun Player.reply(text: String): Boolean { sendMessage(text); return true }

    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        val p = sender as? Player ?: return true
        val id = p.uniqueId
        val op = args.firstOrNull()
        val a = args.getOrNull(1).orEmpty()
        val b = args.getOrNull(2).orEmpty()
        val current = nation(id)
        val name = current ?: a
        val root = "states.$name"
        val seat = config.getString("$root.office.$id")
        val powers = config.getStringList("$root.law.$seat")
        fun can(power: Power) = seat != null && power.name in powers
        fun keys(path: String) = config.getConfigurationSection(path)?.getKeys(false).orEmpty()
        fun money(path: String, delta: Long) = config.set(path, config.getLong(path) + delta)
        fun audit() {
            val events = config.getStringList("$root.audit")
            events.add("${java.time.Instant.now()} $id ${args.joinToString(" ")}")
            config.set("$root.audit", events)
            saveConfig()
        }
        val land = chunk(p.location)
        if (op == "map") return p.reply(config.getString("$land.owner") ?: "미점유")
        if (op == "list") return p.reply(keys("states").joinToString())
        if (current == null) {
            if (!valid(a)) return p.reply("/nt create|join <국가> · list · map")
            when (op) {
                "create" -> {
                    if (config.contains(root)) return p.reply("이미 존재합니다.")
                    config.set("$root.office.$id", "assembly:founder")
                    config.set("$root.law.assembly:founder", Power.entries.map { it.name })
                }
                "join" -> {
                    if (!config.getBoolean("$root.invite.$id")) return p.reply("초대가 필요합니다.")
                    config.set("$root.invite.$id", null)
                }
                else -> return p.reply("/nt create|join <국가>")
            }
            config.set("citizens.$id", name)
            audit()
            return p.reply("$name 시민권 등록")
        }
        val target = server.getPlayerExact(a)
        val treasury = "$root.treasury"
        val denied = "권한 또는 인자를 확인하세요."
        when (op) {
            "info" -> return p.reply("$name · $seat · $powers · 헌법 v${config.getInt("$root.version")} · 국고 ${config.getLong(treasury)} · 세금 ${config.getInt("$root.tax")}")
            "audit" -> return p.reply(config.getStringList("$root.audit").takeLast(8).joinToString("\n"))
            "law" -> return p.reply(keys("$root.law").joinToString("\n") { "$it ${config.getStringList("$root.law.$it")}" })
            "invite" -> {
                if (!can(Power.CITIZENSHIP) || target == null || nation(target.uniqueId) != null) return p.reply(denied)
                config.set("$root.invite.${target.uniqueId}", true)
                target.sendMessage("/nt join $name")
            }
            "appoint", "dismiss" -> {
                val appoint = op == "appoint"
                if (!can(if (appoint) Power.APPOINT else Power.DISMISS) ||
                    target == null || target == p || nation(target.uniqueId) != name ||
                    appoint && b !in keys("$root.law")) return p.reply(denied)
                config.set("$root.office.${target.uniqueId}", if (appoint) b else null)
            }
            "draft" -> {
                val grants = b.uppercase().split(",")
                if (!can(Power.PROPOSE_AMENDMENT) || a.split(":").let { it.size != 2 || !it.all(::valid) } ||
                    grants.any { it !in Power.entries.map(Power::name) }) return p.reply(denied)
                config.set("$root.draft.seat", a)
                config.set("$root.draft.grants", grants)
            }
            "pending" -> return p.reply("${config.getString("$root.draft.seat")} ${config.getStringList("$root.draft.grants")}")
            "ratify" -> {
                val role = config.getString("$root.draft.seat") ?: return p.reply("초안 없음")
                if (!can(Power.RATIFY)) return p.reply(denied)
                val grants = config.getStringList("$root.draft.grants")
                if (role == "assembly:founder" && !grants.containsAll(listOf("RATIFY","PROPOSE_AMENDMENT","APPOINT")))
                    return p.reply("창설 직위의 개정·비준·임명 권한을 유지하세요.")
                config.set("$root.law.$role", grants)
                config.set("$root.draft", null)
                money("$root.version", 1)
            }
            "claim", "release" -> {
                if (!can(Power.TERRITORY)) return p.reply(denied)
                if (op == "claim") {
                    if (!valid(a) || config.contains(land)) return p.reply("빈 청크와 행정구역 이름 필요")
                    config.set("$land.owner", name)
                    config.set("$land.district", a)
                    if (!config.contains("$root.districts.$a")) config.set("$root.districts.$a", 0)
                } else {
                    if (config.getString("$land.owner") != name) return p.reply(denied)
                    config.set(land, null)
                }
            }
            "tax" -> {
                if (!can(Power.TAX)) return p.reply(denied)
                config.set("$root.tax", a.toIntOrNull()?.takeIf { it in 0..64 } ?: return p.reply("0~64"))
            }
            "pay" -> {
                val tax = config.getInt("$root.tax")
                val item = org.bukkit.inventory.ItemStack(org.bukkit.Material.GOLD_INGOT, tax.coerceAtLeast(1))
                if (tax == 0 || !p.inventory.containsAtLeast(item, tax)) return p.reply("납부액 또는 금괴 부족")
                p.inventory.removeItem(item)
                money(treasury, tax.toLong())
            }
            "budget" -> {
                val amount = b.toLongOrNull() ?: return p.reply(denied)
                if (!can(Power.APPROVE_BUDGET) || a !in keys("$root.districts") ||
                    amount !in 1..config.getLong(treasury)) return p.reply(denied)
                money(treasury, -amount)
                money("$root.districts.$a", amount)
            }
            "districts" -> return p.reply(keys("$root.districts").joinToString { "$it ${config.getLong("$root.districts.$it")}" })
            else -> return p.reply("/nt info|invite|appoint|dismiss|law|draft|pending|ratify|audit|claim|release|tax|pay|budget|districts")
        }
        audit()
        return p.reply("적용 완료")
    }

    private fun blocked(p: Player, l: Location): Boolean {
        val owner = config.getString("${chunk(l)}.owner") ?: return false
        return !p.isOp && nation(p.uniqueId) != owner
    }
    @EventHandler fun place(e: BlockPlaceEvent) { if (blocked(e.player,e.block.location)) e.isCancelled = true }
    @EventHandler fun destroy(e: BlockBreakEvent) { if (blocked(e.player,e.block.location)) e.isCancelled = true }
}
