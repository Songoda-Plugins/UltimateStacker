package com.songoda.ultimatestacker.database.repository;

import com.songoda.ultimatestacker.database.entity.SpawnerStackData;
import net.vortexdevelopment.vinject.annotation.component.Repository;
import net.vortexdevelopment.vinject.database.repository.CrudRepository;

import java.math.BigInteger;
import java.util.List;

@Repository
public interface SpawnerRepository extends CrudRepository<SpawnerStackData, BigInteger> {

    @SuppressWarnings("unchecked")
    default List<SpawnerStackData> loadByWorldName(String worldName) {
        return (List<SpawnerStackData>) query(
                "SELECT * FROM stacked_spawners WHERE world = ?",
                List.class,
                worldName
        );
    }

}

