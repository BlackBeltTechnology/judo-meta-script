package hu.blackbelt.judo.meta.script.validation;

/*-
 * #%L
 * JUDO :: Script :: Model :: Eclipse plugin
 * %%
 * Copyright (C) 2018 - 2024 BlackBelt Technology
 * %%
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0.
 *
 * This Source Code may also be made available under the following Secondary
 * Licenses when the conditions for such availability set forth in the Eclipse
 * Public License, v. 2.0 are satisfied: GNU General Public License, version 2
 * with the GNU Classpath Exception which is
 * available at https://www.gnu.org/software/classpath/license.html.
 *
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 * #L%
 */

import hu.blackbelt.judo.meta.expression.adapters.ModelAdapter;
import hu.blackbelt.judo.meta.script.adapters.ScriptModelAdapter;
import hu.blackbelt.judo.meta.script.runtime.ScriptUtils;

/**
 * Holds the context required for Script model validation.
 *
 * <p>Script validation requires access to external adapters that provide
 * metadata about operations, types, and expressions. This context holder
 * provides thread-local access to these dependencies.</p>
 *
 * <p>Usage:</p>
 * <pre>
 * try (var holder = ScriptValidationContextHolder.initialize(scriptAdapter, exprAdapter, scriptUtils)) {
 *     // Run validation
 * }
 * </pre>
 */
public final class ScriptValidationContextHolder implements AutoCloseable {

    private static final ThreadLocal<ScriptValidationContextHolder> CURRENT = new ThreadLocal<>();

    private final ScriptModelAdapter<?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?> scriptAdapter;
    private final ModelAdapter<?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?> exprAdapter;
    private final ScriptUtils scriptUtils;

    private ScriptValidationContextHolder(
            ScriptModelAdapter<?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?> scriptAdapter,
            ModelAdapter<?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?> exprAdapter,
            ScriptUtils scriptUtils) {
        this.scriptAdapter = scriptAdapter;
        this.exprAdapter = exprAdapter;
        this.scriptUtils = scriptUtils;
    }

    /**
     * Initialize the validation context for the current thread.
     *
     * @param scriptAdapter the script model adapter
     * @param exprAdapter the expression model adapter
     * @param scriptUtils the script utilities
     * @return the context holder (use try-with-resources)
     */
    public static ScriptValidationContextHolder initialize(
            ScriptModelAdapter<?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?> scriptAdapter,
            ModelAdapter<?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?> exprAdapter,
            ScriptUtils scriptUtils) {
        ScriptValidationContextHolder holder = new ScriptValidationContextHolder(scriptAdapter, exprAdapter, scriptUtils);
        CURRENT.set(holder);
        return holder;
    }

    /**
     * Get the current validation context for this thread.
     *
     * @return the current context, or null if not initialized
     */
    public static ScriptValidationContextHolder current() {
        return CURRENT.get();
    }

    /**
     * Get the script model adapter.
     *
     * @return the script adapter
     */
    @SuppressWarnings("unchecked")
    public <NE, P extends NE, E extends P, C extends NE, PTE, RTE, TO extends NE, TA, TR, S, M, U, OP, OPP>
    ScriptModelAdapter<NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U, OP, OPP> getScriptAdapter() {
        return (ScriptModelAdapter<NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U, OP, OPP>) scriptAdapter;
    }

    /**
     * Get the expression model adapter.
     *
     * @return the expression adapter
     */
    @SuppressWarnings("unchecked")
    public <NE, P extends NE, E extends P, C extends NE, PTE, RTE, TO extends NE, TA, TR, S, M, U>
    ModelAdapter<NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U> getExprAdapter() {
        return (ModelAdapter<NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U>) exprAdapter;
    }

    /**
     * Get the script utilities.
     *
     * @return the script utils
     */
    public ScriptUtils getScriptUtils() {
        return scriptUtils;
    }

    @Override
    public void close() {
        CURRENT.remove();
    }
}
