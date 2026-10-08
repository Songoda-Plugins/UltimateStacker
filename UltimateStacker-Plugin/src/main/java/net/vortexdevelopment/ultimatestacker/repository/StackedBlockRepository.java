package net.vortexdevelopment.ultimatestacker.repository;

import net.vortexdevelopment.vinject.annotation.component.Repository;
import net.vortexdevelopment.vinject.database.repository.CrudRepository;
import net.vortexdevelopment.ultimatestacker.stack.block.StackedBlockImpl;

import java.math.BigInteger;

@Repository
public interface StackedBlockRepository extends CrudRepository<StackedBlockImpl, BigInteger> {
}