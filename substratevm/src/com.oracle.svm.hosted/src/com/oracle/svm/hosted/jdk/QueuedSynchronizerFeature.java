/*
 * Copyright (c) 2026, 2026, Oracle and/or its affiliates. All rights reserved.
 * DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER.
 *
 * This code is free software; you can redistribute it and/or modify it
 * under the terms of the GNU General Public License version 2 only, as
 * published by the Free Software Foundation.  Oracle designates this
 * particular file as subject to the "Classpath" exception as provided
 * by Oracle in the LICENSE file that accompanied this code.
 *
 * This code is distributed in the hope that it will be useful, but WITHOUT
 * ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License
 * version 2 for more details (a copy is included in the LICENSE file that
 * accompanied this code).
 *
 * You should have received a copy of the GNU General Public License version
 * 2 along with this work; if not, write to the Free Software Foundation,
 * Inc., 51 Franklin St, Fifth Floor, Boston, MA 02110-1301 USA.
 *
 * Please contact Oracle, 500 Oracle Parkway, Redwood Shores, CA 94065 USA
 * or visit www.oracle.com if you need additional information or have any
 * questions.
 */
package com.oracle.svm.hosted.jdk;

import java.lang.reflect.Field;
import java.util.concurrent.locks.AbstractQueuedLongSynchronizer;
import java.util.concurrent.locks.AbstractQueuedSynchronizer;

import com.oracle.svm.core.feature.InternalFeature;
import com.oracle.svm.shared.feature.AutomaticallyRegisteredFeature;
import com.oracle.svm.shared.util.ReflectionUtil;

/**
 * Removes the wait queues of synchronizers that are not held when the image heap is written. A
 * synchronizer allocates the head node of its queue the first time a thread has to wait for it,
 * and keeps it afterwards. Without this, whether a lock in the image heap has a queue depends on
 * whether it happened to be contended during the image build.
 */
@AutomaticallyRegisteredFeature
public class QueuedSynchronizerFeature implements InternalFeature {

    @Override
    public void beforeAnalysis(BeforeAnalysisAccess access) {
        for (Class<?> synchronizerClass : new Class<?>[]{AbstractQueuedSynchronizer.class, AbstractQueuedLongSynchronizer.class}) {
            Field state = ReflectionUtil.lookupField(synchronizerClass, "state");
            for (String queueField : new String[]{"head", "tail"}) {
                access.registerFieldValueTransformer(ReflectionUtil.lookupField(synchronizerClass, queueField),
                                (receiver, originalValue) -> isHeld(state, receiver) ? originalValue : null);
            }
        }
    }

    private static boolean isHeld(Field state, Object synchronizer) {
        try {
            return ((Number) state.get(synchronizer)).longValue() != 0;
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }
}
