package com.iridium.iridiumteams.listeners;

import be.seeseemelk.mockbukkit.MockBukkit;
import be.seeseemelk.mockbukkit.ServerMock;
import be.seeseemelk.mockbukkit.WorldMock;
import com.iridium.iridiumteams.TeamBuilder;
import com.iridium.testplugin.TestPlugin;
import com.iridium.testplugin.TestTeam;
import com.iridium.testplugin.User;
import com.iridium.testplugin.managers.TeamManager;
import org.bukkit.block.Block;
import org.bukkit.event.block.BlockFromToEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BlockFromToListenerTest {

    private ServerMock serverMock;
    private BlockFromToListener<TestTeam, User> listener;

    @BeforeEach
    public void setup() {
        this.serverMock = MockBukkit.mock();
        MockBukkit.load(TestPlugin.class);
        this.listener = new BlockFromToListener<>(TestPlugin.getInstance());
    }

    @AfterEach
    public void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    public void onBlockFromToNotCancelled__SameTeam() {
        TestTeam team = new TeamBuilder().build();
        WorldMock world = serverMock.addSimpleWorld("world");
        Block sourceBlock = world.getBlockAt(0, 64, 0);
        Block targetBlock = world.getBlockAt(1, 64, 0);

        TeamManager.locationTeamMap.put(sourceBlock.getLocation(), team);
        TeamManager.locationTeamMap.put(targetBlock.getLocation(), team);

        BlockFromToEvent event = new BlockFromToEvent(sourceBlock, targetBlock);
        listener.onBlockFromTo(event);

        assertFalse(event.isCancelled());
    }

    @Test
    public void onBlockFromToCancelled__DifferentTeam() {
        TestTeam team1 = new TeamBuilder().build();
        TestTeam team2 = new TeamBuilder().build();
        WorldMock world = serverMock.addSimpleWorld("world");
        Block sourceBlock = world.getBlockAt(0, 64, 0);
        Block targetBlock = world.getBlockAt(1, 64, 0);

        TeamManager.locationTeamMap.put(sourceBlock.getLocation(), team1);
        TeamManager.locationTeamMap.put(targetBlock.getLocation(), team2);

        BlockFromToEvent event = new BlockFromToEvent(sourceBlock, targetBlock);
        listener.onBlockFromTo(event);

        assertTrue(event.isCancelled());
    }

    @Test
    public void onBlockFromToCancelled__FromTeamToWilderness() {
        TestTeam team1 = new TeamBuilder().build();
        WorldMock world = serverMock.addSimpleWorld("world");
        Block sourceBlock = world.getBlockAt(0, 64, 0);
        Block targetBlock = world.getBlockAt(1, 64, 0);

        TeamManager.locationTeamMap.put(sourceBlock.getLocation(), team1);
        TeamManager.locationTeamMap.put(targetBlock.getLocation(), null);

        BlockFromToEvent event = new BlockFromToEvent(sourceBlock, targetBlock);
        listener.onBlockFromTo(event);

        assertTrue(event.isCancelled());
    }

    @Test
    public void onBlockFromToCancelled__FromWildernessToTeam() {
        TestTeam team1 = new TeamBuilder().build();
        WorldMock world = serverMock.addSimpleWorld("world");
        Block sourceBlock = world.getBlockAt(0, 64, 0);
        Block targetBlock = world.getBlockAt(1, 64, 0);

        TeamManager.locationTeamMap.put(sourceBlock.getLocation(), null);
        TeamManager.locationTeamMap.put(targetBlock.getLocation(), team1);

        BlockFromToEvent event = new BlockFromToEvent(sourceBlock, targetBlock);
        listener.onBlockFromTo(event);

        assertTrue(event.isCancelled());
    }

    @Test
    public void onBlockFromToNotCancelled__WildernessToWilderness() {
        WorldMock world = serverMock.addSimpleWorld("world");
        Block sourceBlock = world.getBlockAt(0, 64, 0);
        Block targetBlock = world.getBlockAt(1, 64, 0);

        TeamManager.locationTeamMap.put(sourceBlock.getLocation(), null);
        TeamManager.locationTeamMap.put(targetBlock.getLocation(), null);

        BlockFromToEvent event = new BlockFromToEvent(sourceBlock, targetBlock);
        listener.onBlockFromTo(event);

        assertFalse(event.isCancelled());
    }

    @Test
    public void onBlockFromTo__RedirectsToValidNeighborInSameTeam() {
        TestTeam team1 = new TeamBuilder().build();
        WorldMock world = serverMock.addSimpleWorld("world");
        Block sourceBlock = world.getBlockAt(0, 64, 0);
        sourceBlock.setType(org.bukkit.Material.WATER);

        Block outsideTarget = world.getBlockAt(1, 64, 0);
        Block insideNeighbor = world.getBlockAt(0, 64, 1);

        TeamManager.locationTeamMap.put(sourceBlock.getLocation(), team1);
        TeamManager.locationTeamMap.put(outsideTarget.getLocation(), null);
        TeamManager.locationTeamMap.put(insideNeighbor.getLocation(), team1);

        BlockFromToEvent event = new BlockFromToEvent(sourceBlock, outsideTarget);
        listener.onBlockFromTo(event);

        assertTrue(event.isCancelled());
        org.junit.jupiter.api.Assertions.assertEquals(org.bukkit.Material.WATER, insideNeighbor.getType());
        org.bukkit.block.data.Levelled levelled = (org.bukkit.block.data.Levelled) insideNeighbor.getBlockData();
        org.junit.jupiter.api.Assertions.assertEquals(1, levelled.getLevel());
    }
}
