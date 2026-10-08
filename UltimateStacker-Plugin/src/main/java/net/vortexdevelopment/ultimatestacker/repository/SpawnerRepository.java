package net.vortexdevelopment.ultimatestacker.repository;

import net.vortexdevelopment.vinject.annotation.component.Repository;
import net.vortexdevelopment.vinject.database.repository.CrudRepository;
import net.vortexdevelopment.ultimatestacker.stack.spawner.StackedSpawnerImpl;

import java.math.BigInteger;
import java.util.Optional;

@Repository
public interface SpawnerRepository extends CrudRepository<StackedSpawnerImpl, BigInteger> {
    
}

