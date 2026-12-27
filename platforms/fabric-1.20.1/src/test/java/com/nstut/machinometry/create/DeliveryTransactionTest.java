package com.nstut.machinometry.create;

import java.math.BigInteger;
import io.github.fabricators_of_create.porting_lib.transfer.callbacks.TransactionCallback;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class DeliveryTransactionTest {
    @Test void deliveryRequiresBothNestedAndOuterCommit() {
        for (boolean inner : new boolean[]{false, true}) {
            for (boolean outer : new boolean[]{false, true}) {
                var events = new EventWindow(0);
                try (Transaction parent = Transaction.openOuter()) {
                    try (Transaction child = parent.openNested()) {
                        TransactionCallback.onSuccess(child, () -> events.add(4, 81));
                        if (inner) child.commit();
                    }
                    assertEquals(BigInteger.ZERO, events.read(21));
                    if (outer) parent.commit();
                }
                assertEquals(BigInteger.valueOf(inner && outer ? 81 : 0), events.read(21));
            }
        }
    }
}
