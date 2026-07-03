/*
 * Copyright (c) 2026, Oracle and/or its affiliates. All rights reserved.
 * DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER.
 *
 * This code is free software; you can redistribute it and/or modify it
 * under the terms of the GNU General Public License version 2 only, as
 * published by the Free Software Foundation.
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

/*
 * @test
 * @bug 8387705
 * @summary Test G1 barriers for atomic flat stores with embedded oops.
 * @library /test/lib /
 * @enablePreview
 * @modules java.base/jdk.internal.vm.annotation
 * @requires vm.gc.G1
 * @run driver compiler.valhalla.inlinetypes.TestG1StoreLSpecial
 */

package compiler.valhalla.inlinetypes;

import compiler.lib.ir_framework.CompilePhase;
import compiler.lib.ir_framework.IR;
import compiler.lib.ir_framework.IRNode;
import compiler.lib.ir_framework.Run;
import compiler.lib.ir_framework.Scenario;
import compiler.lib.ir_framework.Test;
import compiler.lib.ir_framework.TestFramework;
import jdk.internal.vm.annotation.NullRestricted;

public class TestG1StoreLSpecial {
    // TODO These should be declared in the shared file
    private static final String STORE = IRNode.START + "g1StoreLSpecialTwoOops" + IRNode.MID;
    private static final String STORE_WITH_BARRIER = STORE + "barrier\\([^)]*\\)" + IRNode.END;
    private static final String STORE_WITH_PRE_BARRIER = STORE + "barrier\\([^)]*pre[^)]*\\)" + IRNode.END;
    private static final String STORE_WITH_POST_BARRIER = STORE + "barrier\\([^)]*post[^)]*notnull[^)]*\\)" + IRNode.END;

    static value class MyValue {
        Object obj1;
        Object obj2;

        MyValue(Object obj1, Object obj2) {
            this.obj1 = obj1;
            this.obj2 = obj2;
        }
    }

    static class Holder {
        @NullRestricted
        MyValue value;

        Holder(MyValue value) {
            this.value = value;
            super();
        }
    }

    static final Object obj = new Object();

    public static void main(String[] args) {
        TestFramework framework = new TestFramework();
        framework.addScenarios(
                new Scenario(0,
                        "--enable-preview",
                        "-XX:+UseG1GC",
                        "-XX:+ReduceInitialCardMarks"),
                new Scenario(1,
                        "--enable-preview",
                        "-XX:+UseG1GC",
                        "-XX:-ReduceInitialCardMarks"));
        framework.start();
    }

    @Test
    @IR(applyIf = {"ReduceInitialCardMarks", "true"},
        failOn = {STORE_WITH_BARRIER},
        phase = CompilePhase.FINAL_CODE)
    @IR(applyIf = {"ReduceInitialCardMarks", "false"},
        failOn = {STORE_WITH_PRE_BARRIER},
        counts = {STORE_WITH_POST_BARRIER, "1"},
        phase = CompilePhase.FINAL_CODE)
    static Holder test(Object obj) {
        if (obj == null) {
            throw new RuntimeException("Unexpected null");
        }
        return new Holder(new MyValue(obj, obj));
    }

    @Run(test = "test")
    static void run() {
        Holder holder = test(obj);
        if (holder.value.obj1 != obj || holder.value.obj2 != obj) {
            throw new RuntimeException("Unexpected result");
        }
    }
}
