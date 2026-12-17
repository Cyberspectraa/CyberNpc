package com.cyberspectraa.cybernpc.entity;

import com.cyberspectraa.cybernpc.dialogue.NpcDialogueController;
import com.cyberspectraa.cybernpc.rift.RiftEscort;
import com.cyberspectraa.cybernpc.town.NpcRoutineData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;

/** A single day/night routine. Combat and Rift escorts have higher goal priority. */
final class NpcRoutineGoal extends Goal {
    private final CyberNpcEntity npc;
    @Nullable private BlockPos target;
    @Nullable private BlockPos stand;
    private boolean bedtime;
    private int retry;

    NpcRoutineGoal(CyberNpcEntity npc) {
        this.npc=npc;setFlags(EnumSet.of(Flag.MOVE));
    }
    @Override public boolean canUse() {
        if(!(npc.level() instanceof ServerLevel level)||!npc.isAlive()||!NpcRoutineData.eligible(npc)
                ||npc.isZombifying()||RiftEscort.active(npc)||NpcDialogueController.isConversing(npc))return false;
        var r=NpcRoutineData.get(level).routine(level,npc.getUUID());
        return r!=null && (level.isNight()?r.bed()!=null:r.work()!=null);
    }
    @Override public boolean canContinueToUse(){return canUse();}
    @Override public boolean requiresUpdateEveryTick(){return true;}
    @Override public void start(){target=null;stand=null;retry=0;}
    @Override public void stop(){
        if(npc.isSleeping())npc.stopSleeping();
        npc.getNavigation().stop();target=null;stand=null;retry=0;
    }
    @Override public void tick(){
        if(!(npc.level() instanceof ServerLevel level))return;
        var r=NpcRoutineData.get(level).routine(level,npc.getUUID());
        if(r==null)return;
        boolean night=level.isNight();
        BlockPos wanted=night?r.bed():r.work();
        if(wanted==null)return;
        if(night!=bedtime||!wanted.equals(target)){
            if(npc.isSleeping())npc.stopSleeping();
            npc.getNavigation().stop();target=wanted;stand=null;retry=0;bedtime=night;
        }
        if(!level.hasChunkAt(target)){
            npc.getNavigation().stop();stand=null;return;
        }
        if(night){
            if(!target.equals(NpcRoutineData.bedHead(level,target))){
                if(npc.isSleeping())npc.stopSleeping();
                npc.getNavigation().stop();stand=null;return;
            }
            if(npc.isSleeping()){npc.getNavigation().stop();return;}
            if(level.getBlockState(target).getValue(BedBlock.OCCUPIED)){
                npc.getNavigation().stop();stand=null;return;
            }
        }else if(level.getBlockState(target).isAir()){
            npc.getNavigation().stop();stand=null;return;
        }
        if(stand!=null && (!canStand(level,stand)||npc.distanceToSqr(Vec3.atBottomCenterOf(stand))<=0.75D)){
            if(canStand(level,stand)){
                npc.getNavigation().stop();
                if(night && !level.getBlockState(target).getValue(BedBlock.OCCUPIED)){
                    npc.setSprinting(false);npc.startSleeping(target);
                }
                return;
            }
            stand=null;npc.getNavigation().stop();retry=0;
        }
        if(--retry>0)return;
        retry=40;
        if(stand!=null && !npc.getNavigation().isDone())return;
        stand=null;
        // Only loaded, walkable spaces beside the chosen block; never teleport.
        List<BlockPos> candidates=new ArrayList<>();
        if(!night)candidates.add(target.above());
        for(Direction direction:Direction.Plane.HORIZONTAL)candidates.add(target.relative(direction));
        if(night){
            BlockPos foot=target.relative(level.getBlockState(target).getValue(BedBlock.FACING).getOpposite());
            for(Direction direction:Direction.Plane.HORIZONTAL)candidates.add(foot.relative(direction));
        }
        candidates.sort(Comparator.comparingDouble(p->npc.distanceToSqr(Vec3.atBottomCenterOf(p))));
        for(BlockPos candidate:candidates){
            if(!canStand(level,candidate))continue;
            if(npc.distanceToSqr(Vec3.atBottomCenterOf(candidate))<=0.75D){stand=candidate;retry=0;return;}
            Path path=npc.getNavigation().createPath(candidate,0);
            if(path!=null && path.canReach() && npc.getNavigation().moveTo(path,0.85D)){
                stand=candidate;return;
            }
        }
    }
    private boolean canStand(ServerLevel level,BlockPos p){
        return level.hasChunkAt(p)&&level.hasChunkAt(p.above())&&level.hasChunkAt(p.below())
                &&level.getBlockState(p).getCollisionShape(level,p).isEmpty()
                &&level.getBlockState(p.above()).getCollisionShape(level,p.above()).isEmpty()
                &&level.getFluidState(p).isEmpty()
                &&level.getBlockState(p.below()).isFaceSturdy(level,p.below(),Direction.UP);
    }
}
