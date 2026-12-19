package com.cyberspectraa.cybernpc.town;

import com.cyberspectraa.cybernpc.entity.CyberNpcEntity;
import com.cyberspectraa.cybernpc.entity.NpcType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.saveddata.SavedData;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Two optional anchors per resident, no rooms, jobs, scans or chunk tickets. */
public final class NpcRoutineData extends SavedData {
    private static final String KEY = "cybernpc_npc_routines";
    public record Routine(String dimension, @Nullable BlockPos bed, @Nullable BlockPos work, boolean automaticBed) {
        public Routine(String dimension, @Nullable BlockPos bed, @Nullable BlockPos work) {
            this(dimension, bed, work, false);
        }
    }
    private final Map<UUID,Routine> routines = new HashMap<>();
    private final Map<BedKey,UUID> beds = new HashMap<>();
    private record BedKey(String dimension, BlockPos pos) {}

    public static boolean eligible(CyberNpcEntity npc) {
        return (npc.getNpcType()==NpcType.MAIN || npc.getNpcType()==NpcType.TOWN)
                && !npc.isSpecialServiceNpc();
    }
    private static String dimension(ServerLevel level) { return level.dimension().location().toString(); }
    public static NpcRoutineData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(NpcRoutineData::load,NpcRoutineData::new,KEY);
    }
    @Nullable public Routine routine(ServerLevel level,UUID id) {
        Routine r=routines.get(id);
        return r!=null && r.dimension().equals(dimension(level)) ? r : null;
    }
    public boolean claimedByOther(ServerLevel level, BlockPos head, UUID id) {
        UUID owner=beds.get(new BedKey(dimension(level),head));
        return owner!=null && !owner.equals(id);
    }
    public boolean assign(ServerLevel level, UUID id, BlockPos pos, boolean bed) {
        Routine old=routine(level,id);
        if(bed && claimedByOther(level,pos,id)) return false;
        replace(id,new Routine(dimension(level),bed?pos.immutable():old==null?null:old.bed(),
                bed?(old==null?null:old.work()):pos.immutable(), !bed && old!=null && old.automaticBed()));
        return true;
    }
    /** Recheck ownership when committing a claim. Never replace a manual bed or a routine in another world. */
    public boolean claimFreeBed(ServerLevel level, UUID id, BlockPos head) {
        Routine old = routines.get(id);
        if (old != null && (old.bed() != null || !old.dimension().equals(dimension(level)))) return false;
        if (claimedByOther(level, head, id)) return false;
        replace(id, new Routine(dimension(level), head.immutable(), old == null ? null : old.work(), true));
        return true;
    }
    public boolean clear(ServerLevel level,UUID id,BlockPos pos,boolean bed) {
        Routine r=routine(level,id);
        if(r==null || !pos.equals(bed?r.bed():r.work()))return false;
        replace(id,new Routine(r.dimension(),bed?null:r.bed(),bed?r.work():null,!bed && r.automaticBed()));
        return true;
    }
    public void remove(UUID id) { replace(id,null); }
    private void replace(UUID id,@Nullable Routine next) {
        Routine old=routines.remove(id);
        if(old!=null && old.bed()!=null)beds.remove(new BedKey(old.dimension(),old.bed()),id);
        if(next!=null && (next.bed()!=null || next.work()!=null)){
            routines.put(id,next);
            if(next.bed()!=null)beds.put(new BedKey(next.dimension(),next.bed()),id);
        }
        setDirty();
    }
    @Nullable public static BlockPos bedHead(ServerLevel level, BlockPos clicked) {
        if(!level.hasChunkAt(clicked))return null;
        var state=level.getBlockState(clicked);
        if(!(state.getBlock() instanceof BedBlock))return null;
        BlockPos head=state.getValue(BedBlock.PART)==BedPart.HEAD?clicked:clicked.relative(state.getValue(BedBlock.FACING));
        if(!level.hasChunkAt(head))return null;
        var hs=level.getBlockState(head);
        if(!(hs.getBlock() instanceof BedBlock)||hs.getValue(BedBlock.PART)!=BedPart.HEAD)return null;
        Direction facing=hs.getValue(BedBlock.FACING);
        BlockPos foot=head.relative(facing.getOpposite());
        if(!level.hasChunkAt(foot))return null;
        var fs=level.getBlockState(foot);
        return fs.getBlock()==hs.getBlock() && fs.getValue(BedBlock.PART)==BedPart.FOOT
                && fs.getValue(BedBlock.FACING)==facing?head.immutable():null;
    }
    public static NpcRoutineData load(CompoundTag tag) {
        NpcRoutineData d=new NpcRoutineData();
        ListTag rows=tag.getList("Routines",Tag.TAG_COMPOUND);
        for(int i=0;i<rows.size();i++){
            CompoundTag row=rows.getCompound(i);
            if(!row.hasUUID("Npc")||row.getString("Dimension").isBlank())continue;
            UUID id=row.getUUID("Npc");
            String dim=row.getString("Dimension");
            BlockPos bed=row.contains("Bed",Tag.TAG_LONG)?BlockPos.of(row.getLong("Bed")):null;
            BlockPos work=row.contains("Work",Tag.TAG_LONG)?BlockPos.of(row.getLong("Work")):null;
            if(bed!=null && d.beds.containsKey(new BedKey(dim,bed)))bed=null;
            if(bed!=null||work!=null)d.replace(id,new Routine(dim,bed,work,bed!=null && row.getBoolean("AutoBed")));
        }
        return d;
    }
    @Override public CompoundTag save(CompoundTag tag) {
        ListTag rows=new ListTag();
        for(var entry:routines.entrySet()){
            CompoundTag row=new CompoundTag();Routine r=entry.getValue();
            row.putUUID("Npc",entry.getKey());row.putString("Dimension",r.dimension());
            if(r.bed()!=null)row.putLong("Bed",r.bed().asLong());
            if(r.automaticBed())row.putBoolean("AutoBed",true);
            if(r.work()!=null)row.putLong("Work",r.work().asLong());
            rows.add(row);
        }
        tag.put("Routines",rows);return tag;
    }
}
