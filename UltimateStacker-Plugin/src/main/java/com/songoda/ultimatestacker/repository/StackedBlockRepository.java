package com.songoda.ultimatestacker.repository;

import net.vortexdevelopment.vinject.annotation.component.Repository;
import net.vortexdevelopment.vinject.database.repository.CrudRepository;
import com.songoda.ultimatestacker.stack.block.StackedBlockImpl;

import java.math.BigInteger;

@Repository
public interface StackedBlockRepository extends CrudRepository<StackedBlockImpl, BigInteger> {
}