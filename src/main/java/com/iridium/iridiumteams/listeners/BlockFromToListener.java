package com.iridium.iridiumteams.listeners;

import com.iridium.iridiumteams.IridiumTeams;
import com.iridium.iridiumteams.database.IridiumUser;
import com.iridium.iridiumteams.database.Team;
import lombok.AllArgsConstructor;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Levelled;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockFromToEvent;

import java.util.Optional;

@AllArgsConstructor
public class BlockFromToListener<T extends Team, U extends IridiumUser<T>> implements Listener {
    private final IridiumTeams<T, U> iridiumTeams;

    private static final BlockFace[] FACES = new BlockFace[]{
            BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST
    };

    @EventHandler(ignoreCancelled = true)
    public void onBlockFromTo(BlockFromToEvent event) {
        Optional<T> team = iridiumTeams.getTeamManager().getTeamViaLocation(event.getToBlock().getLocation());
        int currentTeam = iridiumTeams.getTeamManager().getTeamViaLocation(event.getBlock().getLocation(), team).map(T::getId).orElse(0);

        if (team.map(T::getId).orElse(0) != currentTeam) {
            event.setCancelled(true);

            if (currentTeam != 0) {
                redirectLiquidFlow(event.getBlock(), currentTeam);
            }
        }
    }

    private void redirectLiquidFlow(Block source, int currentTeam) {
        if (!(source.getBlockData() instanceof Levelled)) return;

        Levelled sourceLevelled = (Levelled) source.getBlockData();
        int currentLevel = sourceLevelled.getLevel();

        if (currentLevel >= 7 && currentLevel < 8) return;

        Material liquidType = source.getType();
        int levelStep = (liquidType == Material.LAVA && source.getWorld().getEnvironment() != World.Environment.NETHER) ? 2 : 1;

        int nextLevel = (currentLevel < 8) ? currentLevel + levelStep : 1;
        if (nextLevel > 7) return;

        for (BlockFace face : FACES) {
            Block neighbor = source.getRelative(face);
            Optional<T> neighborTeam = iridiumTeams.getTeamManager().getTeamViaLocation(neighbor.getLocation());
            int neighborTeamId = neighborTeam.map(T::getId).orElse(0);

            if (neighborTeamId == currentTeam && canFlowInto(neighbor, liquidType, nextLevel)) {
                Levelled newLevelled = (Levelled) liquidType.createBlockData();
                newLevelled.setLevel(nextLevel);
                neighbor.setBlockData(newLevelled, true);
            }
        }
    }

    private boolean canFlowInto(Block block, Material liquidType, int nextLevel) {
        if (block.isEmpty()) return true;

        if (block.getType() == liquidType) {
            if (block.getBlockData() instanceof Levelled) {
                Levelled levelled = (Levelled) block.getBlockData();
                return levelled.getLevel() > nextLevel;
            }
            return false;
        }

        return block.isPassable() && !block.getType().isSolid();
    }

}