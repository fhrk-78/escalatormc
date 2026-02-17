package net.harupiza.escalatormc

import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.block.Sign
import org.bukkit.block.sign.Side
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.block.SignChangeEvent
import org.bukkit.event.player.PlayerMoveEvent
import org.bukkit.plugin.java.JavaPlugin
import org.bukkit.scheduler.BukkitScheduler
import org.bukkit.util.Vector
import kotlin.math.round

class Escalatormc(
    // デバッグ用プロパティ
    private val isDebug: Boolean = false
) : JavaPlugin(), Listener {
    override fun onEnable() {
        //saveDefaultConfig()
        server.pluginManager.registerEvents(this, this)
    }

    @EventHandler
    fun onSignChange(event: SignChangeEvent) {
        // 看板が作られたら、通知する
        if (event.lines[0].lowercase() != "[esc]") return
        event.player.sendMessage("You created escalator sign!")
    }

    @EventHandler
    fun onPlayerMove(event: PlayerMoveEvent) {
        // ブロックから2つ下を調べる
        val blockU2b = event.to?.block?.getRelative(0, -2, 0)
        if (blockU2b == null) {
            // なかったらr
            if (isDebug) logger.info("block not found")
            return
        }
        if (blockU2b.state !is Sign) {
            // 看板じゃなかったらr
            if (isDebug) logger.info("not sign")
            return
        }
        val blockU2 = blockU2b.state as Sign

        val toLocation: Location
        val second: Double

        if (blockU2.getSide(Side.FRONT).lines[0].lowercase() == "[esc]") {
            // おもてっかわ
            val loc = blockU2.getSide(Side.FRONT).lines[1].split(',')
            toLocation = Location(event.player.world, loc[0].toDouble(), loc[1].toDouble(), loc[2].toDouble())
            second = loc[3].toDouble()
            if (isDebug) logger.info("toLocation: $toLocation, second: $second")
        }
        else if (blockU2.getSide(Side.BACK).lines[0].lowercase() == "[esc]") {
            // うらっかわ
            val loc = blockU2.getSide(Side.BACK).lines[1].split(',')
            toLocation = Location(event.player.world, loc[0].toDouble(), loc[1].toDouble(), loc[2].toDouble())
            second = loc[3].toDouble()
            if (isDebug) logger.info("toLocation: $toLocation, second: $second")
        }
        else {
            // 正常なエスカレータープロパティじゃなかったらr
            if (isDebug) logger.info("not escalator sign")
            return
        }

        // あとは任せる
        if (isDebug) logger.info("Moving now...")
        movePlayerToLocation(event.player, toLocation, second)
    }

    private fun movePlayerToLocation(player: Player, _targetLocation: Location, totalTimeSeconds: Double) {
        val scheduler: BukkitScheduler = Bukkit.getScheduler()
        var taskId = -1
        taskId = scheduler.scheduleSyncRepeatingTask(this, object : Runnable {
            var targetLocation = _targetLocation
            val distance = player.location.distance(targetLocation)
            var elapsedTime = 0.0

            init {
                player.setGravity(false)
                if (player.location.y < targetLocation.y) targetLocation.y += 0.5
            }

            override fun run() {
                if ((round(player.location.x) == round(targetLocation.x) &&
                            round(player.location.y) == round(targetLocation.y) &&
                            round(player.location.z) == round(targetLocation.z) ||
                            elapsedTime >= totalTimeSeconds)) {
                    targetLocation.yaw = player.location.yaw
                    targetLocation.pitch = player.location.pitch
                    player.teleport(targetLocation)
                    player.setGravity(true)
                    scheduler.cancelTask(taskId)
                    return
                }

                val currentLocation = player.location
                val direction = targetLocation.toVector().subtract(currentLocation.toVector()).normalize()
                player.velocity = direction.multiply(distance / totalTimeSeconds / 20)

                elapsedTime += 1.0 / 20.0
            }
        }, 0, 1)
    }
}
