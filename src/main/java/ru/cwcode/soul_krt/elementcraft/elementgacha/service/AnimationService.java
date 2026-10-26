package ru.cwcode.soul_krt.elementcraft.elementgacha.service;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.data.Directional;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;
import ru.cwcode.cwutils.protocol.Packet;
import ru.cwcode.soul_krt.elementcraft.elementgacha.ElementGacha;
import ru.cwcode.soul_krt.elementcraft.elementgacha.config.animation.AnimationConfig;
import ru.cwcode.tkach.minedi.annotation.Service;

import java.util.concurrent.CompletableFuture;

@Service
public class AnimationService {
    private AnimationConfig animationConfig;
    private ElementGacha elementGacha;

    private AnimationService() {
    }

    public CompletableFuture<Void> run(Player opener, Block caseBlock) {
        Runnable animation = () -> {
            try {
                ArmorStand bomb = Bukkit.getScheduler()
                                        .callSyncMethod(
                                            elementGacha,
                                            () -> spawnBomb(caseBlock)
                                        )
                                        .get();
                moveBomb(bomb, opener, caseBlock);
                Bukkit.getScheduler().runTask(elementGacha, () -> blowup(bomb, caseBlock));
                Thread.sleep(500);
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        };

        return CompletableFuture.runAsync(animation);
    }

    private ArmorStand spawnBomb(Block caseBlock) {
        ItemStack bomb = animationConfig.getBomb();

        Vector caseDirection = ((Directional) caseBlock.getBlockData()).getFacing().getDirection();
        Location spawnLocation = caseBlock.getLocation().add(0.5, 0, 0.5).add(
            caseDirection.multiply(6)
                         .add(
                             new Vector(0, 2, 0)
                         )
                         .toLocation(caseBlock.getWorld())
                         .toCenterLocation()
        );

        Vector direction = caseBlock.getLocation().add(0.5, 0, 0.5).subtract(spawnLocation).toVector().normalize();

        ArmorStand armorStand = (ArmorStand) caseBlock.getWorld().spawnEntity(spawnLocation.setDirection(direction), EntityType.ARMOR_STAND);
        armorStand.setCanTick(false);
        armorStand.setCanMove(false);
        armorStand.setMarker(true);
        armorStand.setVisible(false);
        armorStand.getEquipment().setHelmet(bomb);
        armorStand.setCollidable(false);
        armorStand.setPersistent(false);

        caseBlock.getWorld().playSound(spawnLocation, Sound.ENTITY_WITHER_SHOOT, 1.0f, 1.0f);

        return armorStand;
    }

    private void moveBomb(ArmorStand bomb, Player opener, Block caseBlock) throws InterruptedException {
        Location bombLocation = bomb.getLocation();
        Location endLocation = caseBlock.getLocation().add(0.5, 0, 0.5).add(0, -1, 0);
        double distance = endLocation.distance(bombLocation);

        int fps = 30;
        long delay = animationConfig.getFlyTime() / fps;
        double step = 2 * distance / fps;
        Location stepLocation = endLocation.clone()
                                           .subtract(bombLocation)
                                           .multiply(distance / 120);

        for (double movement = distance; movement > 0; movement -= step) {
            Packet.moveEntity(opener, bomb.getEntityId(), stepLocation.toVector());
            Thread.sleep(delay);
        }
    }

    private void blowup(ArmorStand bomb, Block caseBlock) {
        bomb.remove();
        caseBlock.getWorld().spawnParticle(Particle.EXPLOSION_HUGE, caseBlock.getLocation().add(0.5, 0, 0.5), 3);
        caseBlock.getWorld().playSound(caseBlock.getLocation().add(0.5, 0, 0.5), Sound.ENTITY_GENERIC_EXPLODE, 1.0f, 1.0f);
    }
}
