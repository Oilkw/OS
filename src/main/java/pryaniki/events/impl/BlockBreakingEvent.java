

package pryaniki.events.impl;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import pryaniki.events.api.events.Event;

public record BlockBreakingEvent(BlockPos blockPos, Direction direction) implements Event
{
}


