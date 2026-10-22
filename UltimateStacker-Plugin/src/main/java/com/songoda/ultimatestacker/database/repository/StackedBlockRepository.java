package com.songoda.ultimatestacker.database.repository;

import com.songoda.ultimatestacker.database.entity.BlockStackData;
import net.vortexdevelopment.vinject.annotation.component.Repository;
import net.vortexdevelopment.vinject.database.repository.CrudRepository;

import java.math.BigInteger;
import java.util.List;

@Repository
public interface StackedBlockRepository extends CrudRepository<BlockStackData, BigInteger> {

    @SuppressWarnings("unchecked")
    default List<BlockStackData> loadByWorldName(String worldName) {
        return (List<BlockStackData>) query(
                "SELECT * FROM stacked_blocks WHERE world = ?",
                List.class,
                worldName
        );
    }
}
