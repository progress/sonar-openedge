/********************************************************************************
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

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.inject.Inject;

import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.tree.ParseTree;
import org.prorefactor.core.ABLNodeType;
import org.prorefactor.core.JPNode;
import org.prorefactor.core.nodetypes.FieldRefNode;
import org.prorefactor.core.nodetypes.RecordNameNode;
import org.prorefactor.core.schema.IField;
import org.prorefactor.proparse.antlr4.Proparse.AssignFieldContext;
import org.prorefactor.proparse.antlr4.Proparse.AssignmentListContext;
import org.prorefactor.proparse.antlr4.Proparse.CatchStatementContext;
import org.prorefactor.proparse.antlr4.Proparse.ClearStatementContext;
import org.prorefactor.proparse.antlr4.Proparse.DefineParameterStatementSub2DatasetContext;
import org.prorefactor.proparse.antlr4.Proparse.DisplayItemContext;
import org.prorefactor.proparse.antlr4.Proparse.DisplayItemsOrRecordContext;
import org.prorefactor.proparse.antlr4.Proparse.DisplayStatementContext;
import org.prorefactor.proparse.antlr4.Proparse.EnableStatementContext;
import org.prorefactor.proparse.antlr4.Proparse.ExceptFieldsContext;
import org.prorefactor.proparse.antlr4.Proparse.ExprTermArrayContext;
import org.prorefactor.proparse.antlr4.Proparse.ExprTermAttributeContext;
import org.prorefactor.proparse.antlr4.Proparse.ExprTermInUIContext;
import org.prorefactor.proparse.antlr4.Proparse.ExprTermMethodCallContext;
import org.prorefactor.proparse.antlr4.Proparse.ExprTermOtherContext;
import org.prorefactor.proparse.antlr4.Proparse.ExprTermWidgetContext;
import org.prorefactor.proparse.antlr4.Proparse.ExpressionTermContext;
import org.prorefactor.proparse.antlr4.Proparse.Exprt2FieldContext;
import org.prorefactor.proparse.antlr4.Proparse.FieldContext;
import org.prorefactor.proparse.antlr4.Proparse.FieldExprContext;
import org.prorefactor.proparse.antlr4.Proparse.FieldFrameOrBrowseContext;
import org.prorefactor.proparse.antlr4.Proparse.FormItemContext;
import org.prorefactor.proparse.antlr4.Proparse.FormItemsOrRecordContext;
import org.prorefactor.proparse.antlr4.Proparse.FormatOptionContext;
import org.prorefactor.proparse.antlr4.Proparse.FormatPhraseContext;
import org.prorefactor.proparse.antlr4.Proparse.FunctionParamStandardDatasetContext;
import org.prorefactor.proparse.antlr4.Proparse.ParameterArgDatasetContext;
import org.prorefactor.proparse.antlr4.Proparse.ParameterArgDatasetHandleContext;
import org.prorefactor.proparse.antlr4.Proparse.ParameterArgTableHandleContext;
import org.prorefactor.proparse.antlr4.Proparse.PromptForStatementContext;
import org.prorefactor.proparse.antlr4.Proparse.QueryIdentifierContext;
import org.prorefactor.proparse.antlr4.Proparse.RecordAsFormItemContext;
import org.prorefactor.proparse.antlr4.Proparse.RecordContext;
import org.prorefactor.proparse.antlr4.Proparse.SetStatementContext;
import org.prorefactor.proparse.antlr4.Proparse.UpdateStatementContext;
import org.prorefactor.proparse.antlr4.Proparse.WidNameContext;
import org.prorefactor.treeparser.symbols.Dataset;
import org.prorefactor.treeparser.symbols.FieldBuffer;
import org.prorefactor.treeparser.symbols.FieldContainer;
import org.prorefactor.treeparser.symbols.Query;
import org.prorefactor.treeparser.symbols.Symbol;
import org.prorefactor.treeparser.symbols.TableBuffer;
import org.prorefactor.treeparser.symbols.ValueReference;
import org.prorefactor.treeparser.symbols.ValueReference.Access;
import org.prorefactor.treeparser.symbols.ValueReference.Storage;
import org.prorefactor.treeparser.symbols.Variable;

import eu.rssw.pct.elements.DataType;
import eu.rssw.pct.elements.PrimitiveDataType;

public class TreeParserComputeReferences extends AbstractBlockProparseListener {
  private final List<ValueReference> unresolvedScreenReferences = new ArrayList<>();

  @Inject
  public TreeParserComputeReferences(ParseUnit unit) {
    super(unit);
  }

  @Inject
  public TreeParserComputeReferences(AbstractBlockProparseListener listener) {
    super(listener);
  }

  List<ValueReference> getUnresolvedScreenReferences() {
    return List.copyOf(unresolvedScreenReferences);
  }

  @Override
  public void exitParameterArgTableHandle(ParameterArgTableHandleContext ctx) {
    noteReference(support.getNode(ctx.fieldExpr().field()), contextQualifiers.get(ctx));
  }

  @Override
  public void exitParameterArgDatasetHandle(ParameterArgDatasetHandleContext ctx) {
    noteReference(support.getNode(ctx.fieldExpr().field()), contextQualifiers.get(ctx));
  }

  @Override
  public void exitParameterArgDataset(ParameterArgDatasetContext ctx) {
    noteReference(support.getNode(ctx), contextQualifiers.get(ctx));
  }

  @Override
  public void enterParameterArgDataset(ParameterArgDatasetContext ctx) {
    if (ctx.identifier() != null) {
      var dataset = (Dataset) currentScope.lookupSymbol(ABLNodeType.DATASET.getType(), ctx.identifier().getText());
      if (dataset != null) {
        dataset.noteReference(support.getNode(ctx), ContextQualifier.REF);
        support.getNode(ctx).setSymbol(dataset);
      }
    }
  }

  @Override
  public void exitDefineParameterStatementSub2Dataset(DefineParameterStatementSub2DatasetContext ctx) {
    noteReference(support.getNode(ctx), contextQualifiers.get(ctx));
  }

  @Override
  public void enterDefineParameterStatementSub2Dataset(DefineParameterStatementSub2DatasetContext ctx) {
    if (ctx.identifier() != null) {
      var dataset = (Dataset) currentScope.lookupSymbol(ABLNodeType.DATASET.getType(), ctx.identifier().getText());
      if (dataset != null) {
        dataset.noteReference(support.getNode(ctx), ContextQualifier.REF);
        support.getNode(ctx).setSymbol(dataset);
      }
    }
  }

  @Override
  public void exitFunctionParamStandardDataset(FunctionParamStandardDatasetContext ctx) {
    noteReference(support.getNode(ctx.identifier()), contextQualifiers.get(ctx));
  }

  @Override
  public void enterFunctionParamStandardDataset(FunctionParamStandardDatasetContext ctx) {
    if (ctx.identifier() != null) {
      var dataset = (Dataset) currentScope.lookupSymbol(ABLNodeType.DATASET.getType(), ctx.identifier().getText());
      if (dataset != null) {
        dataset.noteReference(support.getNode(ctx.identifier()), ContextQualifier.REF);
        support.getNode(ctx.identifier()).setSymbol(dataset);
      }
    }
  }

  @Override
  public void enterExprTermAttribute(ExprTermAttributeContext ctx) {
    ContextQualifier cq = contextQualifiers.get(ctx.attributeName().nonPunctuating());
    if (isScreenAttribute(ctx) && !isDirectScreenField(ctx.expressionTerm())) {
      if (cq == null)
        cq = ContextQualifier.REF;
      if (ContextQualifier.isRead(cq))
        unresolvedScreenReferences.add(new ValueReference(Storage.SCREEN, Access.READ, support.getNode(ctx), null, true));
      if (ContextQualifier.isWrite(cq))
        unresolvedScreenReferences.add(new ValueReference(Storage.SCREEN, Access.WRITE, support.getNode(ctx), null, true));
    }
    if (ctx.expressionTerm() instanceof ExprTermOtherContext) {
      ExprTermOtherContext ctx2 = (ExprTermOtherContext) ctx.expressionTerm();
      if (ctx2.expressionTerm2() instanceof Exprt2FieldContext) {
        Exprt2FieldContext fld = (Exprt2FieldContext) ctx2.expressionTerm2();
        widattr(fld, cq, ctx.attributeName().nonPunctuating().getText());
      }
    } else if (ctx.expressionTerm() instanceof ExprTermWidgetContext) {
      widattr(ctx, (ExprTermWidgetContext) ctx.expressionTerm(), cq, ctx.attributeName().nonPunctuating().getText());
    }
  }

  @Override
  public void enterQueryIdentifier(QueryIdentifierContext ctx) {
    Query qry = currentScope.lookupQuery(ctx.identifier().getText());
    JPNode node = support.getNode(ctx);
    if ((node != null) && (qry != null)) {
      node.setSymbol(qry);
    }
  }

  @Override
  public void enterWidName(WidNameContext ctx) {
    if (ctx.systemHandleName() != null || ctx.MENUITEM() != null || ctx.MENU() != null || ctx.SUBMENU() != null) {
      // nothing for the first version
    } else if (ctx.BUFFER() != null) {
      var tableBuffer = currentScope.lookupBuffer(ctx.bufferIdentifier().getText());
      if (tableBuffer != null) {
        tableBuffer.noteReference(support.getNode(ctx), ContextQualifier.SYMBOL);
        setSymbolOnRef(ctx, tableBuffer);
      }
    } else if (ctx.TEMPTABLE() != null) {
      var tableBuffer = currentScope.lookupBuffer(ctx.tempTableIdentifier().getText());
      if (tableBuffer != null) {
        tableBuffer.noteReference(support.getNode(ctx), ContextQualifier.SYMBOL);
        setSymbolOnRef(ctx, tableBuffer);
      }
    } else {
      var symbol = currentScope.lookupSymbol(ctx.getStart().getType(), ctx.getStop().getText());
      if (symbol != null) {
        symbol.noteReference(support.getNode(ctx).getParent(), ContextQualifier.REF);
        setSymbolOnRef(ctx, (Symbol) symbol);
      }
    }
  }

  @Override
  public void enterCatchStatement(CatchStatementContext ctx) {
    super.enterCatchStatement(ctx);
    currentScope.getVariable(ctx.n.getText()).noteReference(support.getNode(ctx), ContextQualifier.UPDATING);
  }

  @Override
  public void enterRecord(RecordContext ctx) {
    RecordNameNode node = (RecordNameNode) support.getNode(ctx);
    if ((node != null) && (node.getTableBuffer() != null))
      node.getTableBuffer().noteReference(node, node.getQualifier());
  }

  @Override
  public void exitField(FieldContext ctx) {
    FieldRefNode refNode = (FieldRefNode) support.getNode(ctx);
    ContextQualifier qual = contextQualifiers.get(ctx);
    if (qual == null)
      qual = ContextQualifier.REF;

    boolean resolvedClassVariable = false;
    if (refNode.getSymbol() == null && support.isClass()) {
      // Class members can be used before their definition.
      FieldLookupResult result = rootScope.getRootBlock().lookupField(ctx.getText(), true);
      if ((result != null) && (result.getSymbol() instanceof Variable variable)) {
        refNode.setSymbol(variable);
        resolvedClassVariable = true;
      }
    }

    if (refNode.getSymbol() != null) {
      Symbol symbol = refNode.getSymbol();
      ContextQualifier referenceQualifier = resolvedClassVariable ? qual : refNode.getQualifier();
      ParseTree parent = ctx.getParent();
      ParseTree usage = parent instanceof FieldExprContext ? parent.getParent() : null;
      ParseTree statement = usage instanceof FormItemContext ? usage.getParent() : null;
      if (statement instanceof FormItemsOrRecordContext)
        statement = statement.getParent();
      ExprTermAttributeContext widgetAttribute = widgetAttribute(ctx, symbol);

      if (widgetAttribute != null && isScreenAttribute(widgetAttribute)) {
        symbol.noteReferenceWithoutValueAccess(refNode, referenceQualifier);
        ContextQualifier attributeQualifier = contextQualifiers.get(widgetAttribute.attributeName().nonPunctuating());
        if (attributeQualifier == null)
          attributeQualifier = ContextQualifier.REF;
        FieldContainer container = attributeContainer(ctx, widgetAttribute);
        if (ContextQualifier.isRead(attributeQualifier))
          symbol.noteValueReference(Storage.SCREEN, Access.READ, refNode, container, false);
        if (ContextQualifier.isWrite(attributeQualifier))
          symbol.noteValueReference(Storage.SCREEN, Access.WRITE, refNode, container, false);
      } else if (widgetAttribute != null) {
        symbol.noteReferenceWithoutValueAccess(refNode, referenceQualifier);
      } else if (usage instanceof AssignFieldContext) {
        symbol.noteReferenceWithoutValueAccess(refNode, referenceQualifier);
        FieldContainer container = refNode.getFieldContainer();
        if (container == null && ctx.fieldFrameOrBrowse() != null)
          container = lookupContainer(ctx.fieldFrameOrBrowse());
        symbol.noteValueReference(Storage.SCREEN, Access.READ, refNode, container, false);
        symbol.noteValueReference(Storage.BUFFER, Access.WRITE, refNode, null, false);
      } else if (statement instanceof PromptForStatementContext || statement instanceof EnableStatementContext) {
        symbol.noteReferenceWithoutValueAccess(refNode, referenceQualifier);
        symbol.noteValueReference(Storage.SCREEN, Access.WRITE, refNode, container(statement), true);
      } else if (statement instanceof SetStatementContext || statement instanceof UpdateStatementContext) {
        FieldContainer container = container(statement);
        symbol.noteReferenceWithoutValueAccess(refNode, referenceQualifier);
        if (statement instanceof UpdateStatementContext) {
          symbol.noteValueReference(Storage.BUFFER, Access.READ, refNode, null, false);
          symbol.noteValueReference(Storage.SCREEN, Access.WRITE, refNode, container, false);
        }
        symbol.noteValueReference(Storage.SCREEN, Access.WRITE, refNode, container, true);
        symbol.noteValueReference(Storage.SCREEN, Access.READ, refNode, container, false);
        symbol.noteValueReference(Storage.BUFFER, Access.WRITE, refNode, null, false);
      } else if ((ctx.INPUT() != null || refNode.getFieldContainer() != null)
          && !ContextQualifier.isWrite(referenceQualifier)) {
        FieldContainer container = refNode.getFieldContainer();
        if (container == null && ctx.fieldFrameOrBrowse() != null)
          container = lookupContainer(ctx.fieldFrameOrBrowse());
        symbol.noteReference(refNode, referenceQualifier, Storage.SCREEN, container);
      } else {
        symbol.noteReference(refNode, referenceQualifier);
      }
      if (refNode.getSymbol() instanceof FieldBuffer) {
        FieldBuffer fb = (FieldBuffer) refNode.getSymbol();
        if (fb.getBuffer() != null) {
          fb.getBuffer().noteReference(refNode, qual);
        }
      }
    }
  }

  @Override
  public void exitDisplayItem(DisplayItemContext ctx) {
    if (ctx.expression() == null || !(ctx.getParent() instanceof DisplayItemsOrRecordContext items)
        || !(items.getParent() instanceof DisplayStatementContext))
      return;
    FieldRefNode target = null;
    for (FormatPhraseContext phrase : ctx.formatPhrase()) {
      for (FormatOptionContext option : phrase.formatOption()) {
        if (option.LEXAT() != null && option.fieldExpr() != null)
          target = (FieldRefNode) support.getNode(option.fieldExpr().field());
      }
    }
    if (target == null) {
      JPNode item = support.getNode(ctx);
      if (item.getFirstChild() instanceof FieldRefNode field)
        target = field;
      else if (item.getFirstChild().getNodeType() == ABLNodeType.ARRAY_REFERENCE
          && item.getFirstChild().getFirstChild() instanceof FieldRefNode field)
        target = field;
    }
    if (target != null && target.getSymbol() != null) {
      JPNode statement = support.getNode(ctx).getStatement();
      target.getSymbol().noteValueReference(Storage.SCREEN, Access.WRITE, target,
          statement == null ? null : statement.getFieldContainer(), false);
    }
  }

  @Override
  public void exitEnableStatement(EnableStatementContext ctx) {
    if (ctx.allExceptFields() == null)
      return;
    FieldContainer container = container(ctx);
    if (container == null)
      return;
    Set<Symbol> excluded = new HashSet<>();
    if (ctx.allExceptFields().exceptFields() != null) {
      for (FieldExprContext field : ctx.allExceptFields().exceptFields().fieldExpr()) {
        JPNode node = support.getNode(field.field());
        if (node != null && node.getSymbol() != null)
          excluded.add(node.getSymbol());
      }
    }
    for (Symbol symbol : container.getAllFields()) {
      if (!excluded.contains(symbol))
        symbol.noteValueReference(Storage.SCREEN, Access.WRITE, support.getNode(ctx), container, true);
    }
  }

  @Override
  public void exitClearStatement(ClearStatementContext ctx) {
    FieldContainer container = container(ctx);
    if (container == null && ctx.frameWidgetName() == null)
      container = currentBlock.getDefaultFrame();
    if (container != null) {
      for (Symbol symbol : container.getAllFields())
        symbol.noteValueReference(Storage.SCREEN, Access.WRITE, support.getNode(ctx), container, true);
    }
  }

  @Override
  public void exitPromptForStatement(PromptForStatementContext ctx) {
    noteFormRecords(ctx.formItemsOrRecord(), ctx.exceptFields(), ctx, false, false);
  }

  @Override
  public void exitSetStatement(SetStatementContext ctx) {
    noteFormRecords(ctx.formItemsOrRecord(), ctx.exceptFields(), ctx, true, false);
  }

  @Override
  public void exitUpdateStatement(UpdateStatementContext ctx) {
    noteFormRecords(ctx.formItemsOrRecord(), ctx.exceptFields(), ctx, true, true);
  }

  @Override
  public void exitDisplayStatement(DisplayStatementContext ctx) {
    RecordAsFormItemContext record = ctx.displayItemsOrRecord().recordAsFormItem();
    if (record != null) {
      for (FieldBuffer field : recordFields(record.record(), ctx.exceptFields())) {
        JPNode node = support.getNode(record.record());
        field.noteValueReference(Storage.BUFFER, Access.READ, node, null, false);
        field.noteValueReference(Storage.SCREEN, Access.WRITE, node, container(ctx), false);
      }
    }
  }

  @Override
  public void exitAssignmentList(AssignmentListContext ctx) {
    if (ctx.record() == null)
      return;
    for (FieldBuffer field : recordFields(ctx.record(), ctx.exceptFields())) {
      JPNode node = support.getNode(ctx.record());
      field.noteValueReference(Storage.SCREEN, Access.READ, node, null, false);
      field.noteValueReference(Storage.BUFFER, Access.WRITE, node, null, false);
    }
  }

  private void noteFormRecords(FormItemsOrRecordContext items, ExceptFieldsContext except, ParseTree statement,
      boolean assign, boolean display) {
    if (items.recordAsFormItem() != null)
      noteFormRecord(items.recordAsFormItem(), except, statement, assign, display);
    for (FormItemContext item : items.formItem()) {
      if (item.recordAsFormItem() != null)
        noteFormRecord(item.recordAsFormItem(), except, statement, assign, display);
    }
  }

  private void noteFormRecord(RecordAsFormItemContext record, ExceptFieldsContext except, ParseTree statement,
      boolean assign, boolean display) {
    JPNode node = support.getNode(record.record());
    FieldContainer container = container(statement);
    for (FieldBuffer field : recordFields(record.record(), except)) {
      if (display) {
        field.noteValueReference(Storage.BUFFER, Access.READ, node, null, false);
        field.noteValueReference(Storage.SCREEN, Access.WRITE, node, container, false);
      }
      field.noteValueReference(Storage.SCREEN, Access.WRITE, node, container, true);
      if (assign) {
        field.noteValueReference(Storage.SCREEN, Access.READ, node, container, false);
        field.noteValueReference(Storage.BUFFER, Access.WRITE, node, null, false);
      }
    }
  }

  private Set<FieldBuffer> recordFields(RecordContext record, ExceptFieldsContext except) {
    Set<FieldBuffer> fields = new HashSet<>();
    JPNode node = support.getNode(record);
    if (!(node instanceof RecordNameNode recordNode) || recordNode.getTableBuffer() == null)
      return fields;
    TableBuffer table = recordNode.getTableBuffer();
    Set<IField> excluded = new HashSet<>();
    if (except != null) {
      for (FieldExprContext field : except.fieldExpr()) {
        JPNode fieldNode = support.getNode(field.field());
        if (fieldNode != null && fieldNode.getSymbol() instanceof FieldBuffer buffer)
          excluded.add(buffer.getField());
      }
    }
    for (IField field : table.getTable().getFieldSet()) {
      if (!excluded.contains(field))
        fields.add(table.getFieldBuffer(field));
    }
    return fields;
  }

  private FieldContainer container(ParseTree statement) {
    JPNode node = support.getNode(statement);
    return node == null ? null : node.getFieldContainer();
  }

  private ExprTermAttributeContext widgetAttribute(FieldContext field, Symbol symbol) {
    if (!(symbol instanceof Primitive primitive) || primitive.getDataType() == null
        || primitive.getDataType().getPrimitive() == PrimitiveDataType.HANDLE
        || primitive.getDataType().getPrimitive() == PrimitiveDataType.CLASS)
      return null;
    ParseTree current = field.getParent();
    while (current instanceof Exprt2FieldContext || current instanceof ExprTermOtherContext
        || current instanceof ExprTermArrayContext || current instanceof ExprTermInUIContext) {
      current = current.getParent();
    }
    if (current instanceof ExprTermAttributeContext attribute)
      return attribute;
    return null;
  }

  private boolean isScreenAttribute(ExprTermAttributeContext attribute) {
    String name = attribute.attributeName().getText();
    return attribute.attributeName().getStart().getType() == ABLNodeType.SCREENVALUE.getType()
        || "screen-value".equalsIgnoreCase(name) || "input-value".equalsIgnoreCase(name);
  }

  private boolean isDirectScreenField(ExpressionTermContext term) {
    if (term instanceof ExprTermArrayContext array)
      return isDirectScreenField(array.expressionTerm());
    if (term instanceof ExprTermInUIContext inUI)
      return isDirectScreenField(inUI.expressionTerm());
    if (term instanceof ExprTermOtherContext other && other.expressionTerm2() instanceof Exprt2FieldContext field) {
      JPNode node = support.getNode(field.field());
      if (node != null && node.getSymbol() instanceof Primitive primitive && primitive.getDataType() != null) {
        var type = primitive.getDataType().getPrimitive();
        return type != PrimitiveDataType.HANDLE && type != PrimitiveDataType.CLASS;
      }
    }
    return false;
  }

  private FieldContainer attributeContainer(FieldContext field, ExprTermAttributeContext attribute) {
    ParseTree current = field.getParent();
    while (current != attribute) {
      if (current instanceof ExprTermInUIContext inUI)
        return lookupContainer(inUI);
      current = current.getParent();
    }
    if (attribute.getParent() instanceof ExprTermInUIContext inUI)
      return lookupContainer(inUI);
    return null;
  }

  private FieldContainer lookupContainer(ExprTermInUIContext inUI) {
    String name = inUI.inuic().widgetname().getText();
    if (inUI.inuic().FRAME() != null)
      return (FieldContainer) currentScope.lookupWidget(ABLNodeType.FRAME.getType(), name);
    if (inUI.inuic().BROWSE() != null) {
      var widget = currentScope.lookupFieldLevelWidget(name);
      if (widget instanceof FieldContainer container)
        return container;
    }
    return null;
  }

  private FieldContainer lookupContainer(FieldFrameOrBrowseContext frameOrBrowse) {
    String name = frameOrBrowse.widgetname().getText();
    if (frameOrBrowse.FRAME() != null)
      return (FieldContainer) currentScope.lookupWidget(ABLNodeType.FRAME.getType(), name);
    var widget = currentScope.lookupFieldLevelWidget(name);
    return widget instanceof FieldContainer container ? container : null;
  }

  private void setSymbolOnRef(ParserRuleContext ctx, Symbol symbol) {
    if (support.getNode(ctx).getNodeType() == ABLNodeType.WIDGET_REF) {
      support.getNode(ctx).setSymbol(symbol);
    } else if (support.getNode(ctx).getParent() != null) {
      support.getNode(ctx).getParent().setSymbol(symbol);
    }
  }

  private void noteReference(JPNode node, ContextQualifier cq) {
    if (node == null)
      return;
    if ((node.getSymbol() != null)
        && ((cq == ContextQualifier.UPDATING) || (cq == ContextQualifier.REFUP) || (cq == ContextQualifier.OUTPUT))) {
      node.getSymbol().noteReference(node, cq);
    }
  }

  // Called from expressionTerm rule (expressionTerm2 option) and widattr rule (widattrExprt2 option)
  // Tries to add references to variables/properties of current class, or references to static classes
  // And references to current variables / properties through another object reference
  private void widattr(Exprt2FieldContext ctx2, ContextQualifier cq, String right) {
    String clsRef = ctx2.field().getText();
    String clsName = rootScope.getClassName();

    boolean isFullStaticRef = (clsRef != null) && clsRef.equalsIgnoreCase(clsName);
    boolean isShortStaticRef = (clsRef != null) && (clsRef.indexOf('.') == -1) && (clsName != null)
        && clsRef.equalsIgnoreCase(clsName.substring(clsName.lastIndexOf('.') + 1));
    boolean isStaticRef = isFullStaticRef || isShortStaticRef;

    JPNode fieldNode = support.getNode(ctx2.field());
    boolean isExpr = (fieldNode != null) && fieldNode.isIExpression();
    DataType dt = isExpr ? fieldNode.asIExpression().getDataType() : null;
    boolean isRefToCurrentClass = (dt != null) && (dt.getClassName() != null)
        && (dt.getClassName().equalsIgnoreCase(rootScope.getClassName()));

    if (isStaticRef || isRefToCurrentClass) {
      FieldLookupResult result = currentBlock.lookupField(right, true);
      if ((result != null) && (result.getSymbol() instanceof Variable)) {
        result.getSymbol().noteReference(support.getNode(ctx2.getParent().getParent()), cq);
      }
    }
  }

  private void widattr(ParseTree ctx, ExprTermWidgetContext ctx2, ContextQualifier cq, String right) {
    if ((ctx2.widName().systemHandleName() != null) && (ctx2.widName().systemHandleName().THISOBJECT() != null)) {
      FieldLookupResult result = rootScope.getRootBlock().lookupField(right, true);
      if (result == null)
        return;
      if (result.getSymbol() instanceof Variable) {
        result.getSymbol().noteReference(support.getNode(ctx), cq);
        // If using chained expression, then we add a REF reference
        if ((cq != ContextQualifier.REF) && ((ctx.getParent() instanceof ExprTermMethodCallContext)
            || (ctx.getParent() instanceof ExprTermAttributeContext))) {
          result.getSymbol().noteReference(support.getNode(ctx), ContextQualifier.REF);
        } else if (support.getNode(ctx) != null) {
          support.getNode(ctx).setSymbol((Variable) result.getSymbol());
        }
      }
    }
  }

}
