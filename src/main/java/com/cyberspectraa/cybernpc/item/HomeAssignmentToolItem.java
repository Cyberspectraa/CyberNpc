package com.cyberspectraa.cybernpc.item;

import com.cyberspectraa.cybernpc.entity.CyberNpcEntity;
import com.cyberspectraa.cybernpc.town.NpcRoutineData;
import com.cyberspectraa.cybernpc.entity.TownWalk;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import javax.annotation.Nullable;
import java.util.List;

/** Reuses the retired tool's item ID without reviving the old room system. */
public final class HomeAssignmentToolItem extends Item {
    private static final String DATA="CyberNpcRoutineTool";
    public HomeAssignmentToolItem(Properties properties){super(properties);}
    @Override public InteractionResult interactLivingEntity(ItemStack stack,Player player,LivingEntity target,InteractionHand hand){
        if(!(target instanceof CyberNpcEntity npc))return InteractionResult.PASS;
        if(!player.level().isClientSide){
            if(!player.hasPermissions(2)){tell(player,"Only operators can assign NPC routines.");}
            else if(!NpcRoutineData.eligible(npc)||!npc.isAlive()){tell(player,"Select a Main or Town NPC without a special service role.");}
            else{
                CompoundTag tag=stack.getOrCreateTagElement(DATA);
                tag.putUUID("Npc",npc.getUUID());tag.putString("Dimension",npc.level().dimension().location().toString());
                tag.putString("Name",npc.getName().getString());
                tell(player,"Selected "+npc.getName().getString()+". Right-click a bed or a daytime block.");
            }
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }
    public static void handleFloorClick(ServerPlayer player,ItemStack stack,BlockPos clicked,boolean upwardFace,boolean removing){
        if(!player.hasPermissions(2)){tell(player,"Only operators can assign NPC routines.");return;}
        CompoundTag tag=stack.getTagElement(DATA);
        if(tag==null||!tag.hasUUID("Npc")){tell(player,"Right-click a Main or Town NPC first.");return;}
        ServerLevel level=player.serverLevel();
        if(!level.dimension().location().toString().equals(tag.getString("Dimension"))){tell(player,"Select an NPC in this dimension.");return;}
        var id=tag.getUUID("Npc");
        if(!(level.getEntity(id) instanceof CyberNpcEntity npc)||!npc.isAlive()||!NpcRoutineData.eligible(npc)){
            tell(player,"The selected NPC must be loaded. Select them again nearby.");return;
        }
        var state=level.getBlockState(clicked);
        boolean bed=state.getBlock() instanceof BedBlock;
        BlockPos pos=bed?NpcRoutineData.bedHead(level,clicked):clicked;
        if(pos==null){tell(player,"That bed is incomplete.");return;}
        NpcRoutineData data=NpcRoutineData.get(level);
        String label=bed?"bed":"daytime spot";
        if(removing){
            tell(player,data.clear(level,id,pos,bed)?"Cleared "+tag.getString("Name")+"'s "+label+".":"That is not this NPC's assigned "+label+".");
        }else if(!TownWalk.allows(npc,pos) || (bed && !TownWalk.bedInside(npc,pos))){
            tell(player,bed?"Place both halves of the bed inside the Spawn Ward.":"Choose a daytime spot inside the Spawn Ward.");
        }else if(bed && level.getBlockState(pos).getValue(BedBlock.OCCUPIED)
                && !(npc.isSleeping()&&npc.getSleepingPos().filter(pos::equals).isPresent())){
            tell(player,"That bed is occupied.");
        }else{
            tell(player,data.assign(level,id,pos,bed)?"Assigned "+tag.getString("Name")+"'s "+label+".":"That bed belongs to another NPC.");
        }
    }
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
        ItemStack stack=player.getItemInHand(hand);
        if(!level.isClientSide){
            if(!player.hasPermissions(2))tell(player,"Only operators can assign NPC routines.");
            else if(player.isShiftKeyDown()){stack.removeTagKey(DATA);tell(player,"Selection cleared. Existing assignments remain.");}
            else{
                CompoundTag tag=stack.getTagElement(DATA);
                tell(player,tag!=null&&tag.hasUUID("Npc")?"Selected "+tag.getString("Name")+". Click a bed or work/hangout block.":"Right-click a Main or Town NPC first.");
            }
        }
        return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
    }
    @Override public void appendHoverText(ItemStack stack,@Nullable Level level,List<Component> tooltip,TooltipFlag flag){
        tooltip.add(Component.literal("Operator tool | Right-click NPC to select").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Click bed: sleep | Click other block: daytime spot").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Sneak-click assigned block to clear it").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Sneak-click air to clear selection").withStyle(ChatFormatting.GRAY));
        CompoundTag tag=stack.getTagElement(DATA);
        if(tag!=null&&tag.hasUUID("Npc"))tooltip.add(Component.literal("Selected: "+tag.getString("Name")).withStyle(ChatFormatting.GOLD));
    }
    private static void tell(Player player,String message){player.displayClientMessage(Component.literal(message),false);}
}
