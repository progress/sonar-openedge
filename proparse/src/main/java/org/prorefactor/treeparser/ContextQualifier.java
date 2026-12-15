/********************************************************************************
 * Copyright (c) 2003-2015 John Green
 * Copyright (c) 2015-2026 Progress Software Corporation
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0.
 *
 * This Source Code may also be made available under the following Secondary
 * Licenses when the conditions for such availability set forth in the Eclipse
 * Public License, v. 2.0 are satisfied: GNU Lesser General Public License v3.0
 * which is available at https://www.gnu.org/licenses/lgpl-3.0.txt
 *
 * SPDX-License-Identifier: EPL-2.0 OR LGPL-3.0
 ********************************************************************************/
package org.prorefactor.treeparser;

/**
 * Context qualifiers
 */
public enum ContextQualifier {
  /**
   * Is the symbol reference also an initializer? i.e. An input parameter. Also used in FIND statement for record
   * buffer.
   */
  INIT(true, false),
  /**
   * Referencing the symbol's <b>value</b>.
   */
  REF(true, false),
  /**
   * Reference and update the symbol's value. Usually this is in an UPDATE statement, which displays and updates.
   */
  REFUP(true, true),
  /**
   * Updating the symbol's value as an output parameter of a procedure
   */
  OUTPUT(false, true),
  /**
   * Updating the symbol's value.
   */
  UPDATING(false, true),
  /**
   * Creating (thus updating) symbol's value with a GUI component
   */
  UPDATING_UI(false, true),
  /**
   * We are strictly referencing the symbol - not its value. Used both for field and table symbols. For table symbols,
   * the lookup is done by schema symbols first, buffer symbols second.
   */
  SYMBOL(false, false),
  /**
   * Referencing a buffer symbol. The lookup is done by buffer symbols first, schema symbols second.
   */
  BUFFERSYMBOL(false, false),
  /**
   * A temp or work table symbol.
   */
  TEMPTABLESYMBOL(false, false),
  /**
   * A schema table symbol.
   */
  SCHEMATABLESYMBOL(false, false),
  /**
   * INIT, but for a "weak" scoped buffer
   */
  INITWEAK(true, false),
  /**
   * Static reference to class
   */
  STATIC(false, false),
  /**
   * Asynchronous RUN, or OUTPUT parameter
   */
  ASYNCHRONOUS(false, false),
  /**
   * Reading the screen value of the field (and not the value of the variable or field itself). For example
   * <code>INPUT FRAME f x</code>, <code>x ENTERED</code> or <code>x:SCREEN-VALUE</code>.
   */
  SCREEN_VALUE_READ(false, false, true, false),
  /**
   * Changing (or allowing the user to change) the screen value of the field, without changing the value of the
   * variable or field itself. For example <code>PROMPT-FOR x</code>, <code>ENABLE x</code>,
   * <code>DISPLAY expr @ x</code> or <code>x:SCREEN-VALUE = expr</code>.
   */
  SCREEN_VALUE_WRITE(false, false, false, true),
  /**
   * Reading and changing the screen value of the field, for example <code>x:SCREEN-VALUE += expr</code>.
   */
  SCREEN_VALUE_REFUP(false, false, true, true),
  /**
   * Referencing the symbol's value, and copying it to the screen value. Used in DISPLAY statement.
   */
  REF_SCREEN_VALUE_WRITE(true, false, false, true),
  /**
   * Reference and update the symbol's value through the screen value. Used in UPDATE statement, which displays the
   * value, lets the user change the screen value, then assigns the screen value to the symbol.
   */
  REFUP_SCREEN_VALUE(true, true, true, true),
  /**
   * Update the symbol's value through the screen value. Used in SET statement, which lets the user change the screen
   * value, then assigns the screen value to the symbol.
   */
  UPDATING_SCREEN_VALUE(false, true, true, true),
  /**
   * Update the symbol's value from the screen value. Used in ASSIGN statement without '=' ('ASSIGN x').
   */
  UPDATING_SCREEN_VALUE_READ(false, true, true, false);

  private final boolean read;
  private final boolean write;
  private final boolean screenValueRead;
  private final boolean screenValueWrite;

  private ContextQualifier(boolean read, boolean write) {
    this(read, write, false, false);
  }

  private ContextQualifier(boolean read, boolean write, boolean screenValueRead, boolean screenValueWrite) {
    this.read = read;
    this.write = write;
    this.screenValueRead = screenValueRead;
    this.screenValueWrite = screenValueWrite;
  }

  /**
   * Returns the equivalent context qualifier when screen value is not taken into account. This is the qualifier that
   * was in use before screen value tracking, and it is used for record buffers and for field lookup.
   */
  public ContextQualifier getValueQualifier() {
    switch (this) {
      case SCREEN_VALUE_READ:
      case SCREEN_VALUE_REFUP:
      case REF_SCREEN_VALUE_WRITE:
        return REF;
      case SCREEN_VALUE_WRITE:
        return SYMBOL;
      case REFUP_SCREEN_VALUE:
        return REFUP;
      case UPDATING_SCREEN_VALUE:
      case UPDATING_SCREEN_VALUE_READ:
        return UPDATING;
      default:
        return this;
    }
  }

  /**
   * Is symbol's value "read" in this context?
   */
  public static boolean isRead(ContextQualifier cq) {
    return (cq != null) && cq.read;
  }

  /**
   * Is the symbol's value "written" in this context?
   */
  public static boolean isWrite(ContextQualifier cq) {
    return (cq != null) && cq.write;
  }

  /**
   * Is the symbol "referenced" in this context, without its value being read or written? This is also true when only
   * the screen value is accessed.
   */
  public static boolean isReference(ContextQualifier cq) {
    return (cq == SYMBOL) || ((cq != null) && !cq.read && !cq.write && (cq.screenValueRead || cq.screenValueWrite));
  }

  /**
   * Is the screen value of the symbol "read" in this context?
   */
  public static boolean isScreenValueRead(ContextQualifier cq) {
    return (cq != null) && cq.screenValueRead;
  }

  /**
   * Is the screen value of the symbol "written" in this context?
   */
  public static boolean isScreenValueWrite(ContextQualifier cq) {
    return (cq != null) && cq.screenValueWrite;
  }

}
