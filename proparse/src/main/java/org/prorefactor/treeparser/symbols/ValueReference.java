/********************************************************************************
 * Copyright (c) 2026 Progress Software Corporation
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
package org.prorefactor.treeparser.symbols;

import java.util.Objects;

import org.prorefactor.core.JPNode;

/**
 * A statically identifiable access to a variable, field, or its screen value. BUFFER refers to the variable or
 * record-buffer value; SCREEN refers to a frame or browse value. The container is null for buffer accesses or when the
 * screen container cannot be resolved. Potential accesses represent effects such as input to an enabled widget.
 */
public record ValueReference(Storage storage, Access access, JPNode node, FieldContainer container,
    boolean potential) {
  public ValueReference {
    Objects.requireNonNull(storage);
    Objects.requireNonNull(access);
  }

  public enum Storage {
    BUFFER, SCREEN
  }

  public enum Access {
    READ, WRITE
  }
}
