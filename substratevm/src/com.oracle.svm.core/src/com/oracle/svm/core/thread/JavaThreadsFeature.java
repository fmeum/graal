/*
 * Copyright (c) 2017, 2019, Oracle and/or its affiliates. All rights reserved.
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
package com.oracle.svm.core.thread;

import com.oracle.svm.core.feature.InternalFeature;
import com.oracle.svm.core.heap.ReferenceHandlerThread;
import com.oracle.svm.core.thread.VMOperationControl.VMOperationThread;
import com.oracle.svm.shared.util.ReflectionUtil;

public abstract class JavaThreadsFeature implements InternalFeature {

    /**
     * Returns the id that a thread of the image builder has in the image.
     *
     * The threads that the VM itself creates at image build time have fixed ids. Their ids in the
     * image builder depend on the number of threads that the builder created before, which can be
     * different when the same image is built again.
     *
     * The fixed ids cannot be the ids of other threads in the image heap. The builder JVM already
     * uses the lowest ids during its startup, before it can run code that creates such threads.
     */
    protected static long threadId(Thread thread) {
        long primordialThreadId = ReflectionUtil.readStaticField(Thread.class, "PRIMORDIAL_TID");
        if (thread == PlatformThreads.singleton().mainThread) {
            return primordialThreadId;
        }
        Object task = getTask(thread);
        if (task instanceof ReferenceHandlerThread) {
            return primordialThreadId + 1;
        } else if (task instanceof VMOperationThread) {
            return primordialThreadId + 2;
        }
        return JavaThreads.getThreadId(thread);
    }

    private static Object getTask(Thread thread) {
        /* Virtual threads do not have a holder. */
        Object holder = ReflectionUtil.readField(Thread.class, "holder", thread);
        return holder == null ? null : ReflectionUtil.readField(holder.getClass(), "task", holder);
    }
}
