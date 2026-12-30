/*
 * Copyright (c) 2019-2026 by Marcel Fest, Rajib Deka, Marc Weise & Oliver Boehm
 *
 * This program is free software; you can redistribute it and/or modify it under the terms of the
 * GNU Lesser General Public License as published by the Free Software Foundation; either version 3
 * of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without
 * even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 *
 * See the GNU Lesser General Public License for more details. You should have received a copy of
 * the GNU Lesser General Public License along with this program; if not, see
 * <http://www.gnu.org/licenses/>.
 */
package org.cups4j;

/**
 * IPP printer states as defined by RFC 8011 (section 5.4.11).
 */
public enum PrinterStateEnum {
    /**
     * The printer is ready to accept jobs (IPP {@code printer-state} value 3).
     */
    IDLE(3, "idle"),
    /**
     * The printer is processing a job (IPP {@code printer-state} value 4).
     */
    PROCESSING(4, "processing"),
    /**
     * The printer is stopped and requires operator intervention (IPP {@code printer-state} value 5).
     */
    STOPPED(5, "stopped");

    /**
     * Deprecated alias for {@link #PROCESSING}.
     *
     * @deprecated use {@link #PROCESSING} instead
     */
    @Deprecated(forRemoval = true)
    public static final PrinterStateEnum PRINTING = PROCESSING;

    private final int value;
    private final String stateName;

    PrinterStateEnum(int value, String stateName) {
        this.value = value;
        this.stateName = stateName;
    }

    /**
     * Returns the IPP name of this printer state.
     *
     * @return the IPP name of this printer state
     */
    @Override
    public String toString() {
        return this.stateName;
    }

    /**
     * Returns the numeric IPP {@code printer-state} value.
     *
     * @return the numeric IPP value of this printer state
     */
    public Integer getValue() {
        return value;
    }

    /**
     * Returns the IPP name of this printer state.
     *
     * @return the IPP name of this printer state
     */
    public String getStateName() {
        return stateName;
    }

    /**
     * Returns the printer state for the given numeric IPP value.
     *
     * @param value numeric IPP {@code printer-state} value
     * @return the matching printer state, or {@code null} if none matches
     */
    public static PrinterStateEnum fromInteger(Integer value) {
        if (value != null) {
            for (PrinterStateEnum printerState : PrinterStateEnum.values()) {
                if (value.equals(printerState.getValue())) {
                    return printerState;
                }
            }
        }
        return null;
    }

    /**
     * Returns the printer state for the given IPP name, ignoring case.
     *
     * @param stateName name of the printer state
     * @return the matching printer state, or {@code null} if none matches
     */
    public static PrinterStateEnum fromStateName(String stateName) {
        if (stateName != null) {
            for (PrinterStateEnum printerState : PrinterStateEnum.values()) {
                if (stateName.equalsIgnoreCase(printerState.getStateName())) {
                    return printerState;
                }
            }
        }
        return null;
    }

}
