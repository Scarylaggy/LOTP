package com.bs.lotp.desktop.ui;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StatusTest {

    @Test
    void defaultSortOrderPutsActionableRowsFirst() {
        List<Status> ordered = Arrays.stream(Status.values())
                .sorted(Comparator.comparingInt(Status::sortRank))
                .toList();

        assertEquals(List.of(
                Status.UPDATE_AVAILABLE,
                Status.INSTALLED,
                Status.UNAVAILABLE,
                Status.NOT_INSTALLED), ordered);
    }
}
