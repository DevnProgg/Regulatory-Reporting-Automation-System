package com.wisetech.rras.service;

import com.wisetech.rras.enums.RunStatus;
import com.wisetech.rras.model.snapshot.SnapshotRun;
import com.wisetech.rras.repository.SnapshotRepository;
import org.springframework.stereotype.Service;

import java.time.ZonedDateTime;
import java.util.List;

@Service
public class SnapshotService {
    private final SnapshotRepository snapshotRepository;

    public SnapshotService(SnapshotRepository snapshotRepository) {
        this.snapshotRepository = snapshotRepository;
    }

    public List<SnapshotRun> findAll() {
        return snapshotRepository.findAll();
    }

    public SnapshotRun approve(int snapshotId) {
        SnapshotRun run = snapshotRepository.findById(snapshotId).orElseThrow();
        run.setStatus(RunStatus.APPROVED);
        run.setApprovedAt(ZonedDateTime.now());
        return snapshotRepository.save(run);
    }
}
