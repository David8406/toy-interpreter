package interpreter.model.stmt;

import interpreter.exceptions.MyException;
import interpreter.exceptions.TypeCheckException;
import interpreter.model.adt.IDictionary;
import interpreter.model.adt.MyDictionary;
import interpreter.model.exp.*;
import interpreter.model.type.BoolType;
import interpreter.model.type.IType;
import interpreter.model.type.IntType;
import interpreter.model.value.BoolValue;
import interpreter.model.value.IntValue;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StmtTypecheckTest {
    private final IDictionary<String, IType> env = new MyDictionary<>();

    private static IExp num(int n) { return new ValueExp(new IntValue(n)); }

    @Test
    void declarationAddsTheVariable() throws MyException {
        IDictionary<String, IType> after = new VarDeclStmt("v", new IntType()).typecheck(env);
        assertEquals(new IntType(), after.lookup("v"));
    }

    @Test
    void secondDeclarationIsRejected() {
        IStmt program = new CompStmt(new VarDeclStmt("v", new IntType()),
                new VarDeclStmt("v", new BoolType()));
        assertThrows(TypeCheckException.class, () -> program.typecheck(env));
    }

    @Test
    void assignmentOfTheRightTypeIsAccepted() throws MyException {
        IStmt program = new CompStmt(new VarDeclStmt("v", new IntType()),
                new AssignStmt("v", num(2)));
        program.typecheck(env);
    }

    @Test
    void assignmentOfTheWrongTypeIsRejected() {
        IStmt program = new CompStmt(new VarDeclStmt("v", new IntType()),
                new AssignStmt("v", new ValueExp(new BoolValue(true))));
        assertThrows(TypeCheckException.class, () -> program.typecheck(env));
    }

    @Test
    void assignmentToAnUndeclaredVariableIsRejected() {
        assertThrows(TypeCheckException.class,
                () -> new AssignStmt("x", num(2)).typecheck(env));
    }

    @Test
    void useBeforeDeclarationIsRejected() {
        IStmt program = new CompStmt(new AssignStmt("v", num(2)),
                new VarDeclStmt("v", new IntType()));
        assertThrows(TypeCheckException.class, () -> program.typecheck(env));
    }

    @Test
    void printOfAnIllTypedExpressionIsRejected() {
        IStmt print = new PrintStmt(new ArithExp(ArithOp.ADD,
                new ValueExp(new BoolValue(true)), num(1)));
        assertThrows(TypeCheckException.class, () -> print.typecheck(env));
    }

    @Test
    void nopKeepsTheEnvironment() throws MyException {
        assertSame(env, new NopStmt().typecheck(env));
    }

    @Test
    void ifWithANonBooleanConditionIsRejected() {
        IStmt program = new CompStmt(new VarDeclStmt("v", new IntType()),
                new IfStmt(new VarExp("v"), new NopStmt(), new NopStmt()));
        assertThrows(TypeCheckException.class, () -> program.typecheck(env));
    }

    @Test
    void aVariableDeclaredInABranchIsUnknownAfterTheIf() {
        // bool c; (if c then int x else int x); print(x)
        IStmt program = new CompStmt(new VarDeclStmt("c", new BoolType()),
                new CompStmt(new IfStmt(new VarExp("c"),
                        new VarDeclStmt("x", new IntType()),
                        new VarDeclStmt("x", new IntType())),
                        new PrintStmt(new VarExp("x"))));
        assertThrows(TypeCheckException.class, () -> program.typecheck(env));
    }

    @Test
    void branchesCanUseTheOuterVariables() throws MyException {
        // int v; (if (v < 1) then v = 2 else v = 3)
        IStmt program = new CompStmt(new VarDeclStmt("v", new IntType()),
                new IfStmt(new RelationalExp(RelOp.LT, new VarExp("v"), num(1)),
                        new AssignStmt("v", num(2)),
                        new AssignStmt("v", num(3))));
        program.typecheck(env);
    }

    @Test
    void whileWithANonBooleanConditionIsRejected() {
        // int v; while (v) print(v)
        IStmt program = new CompStmt(new VarDeclStmt("v", new IntType()),
                new WhileStmt(new VarExp("v"), new PrintStmt(new VarExp("v"))));
        assertThrows(TypeCheckException.class, () -> program.typecheck(env));
    }

    @Test
    void aVariableDeclaredInAWhileBodyIsUnknownAfterIt() {
        // bool b; (while (b) int x); print(x)
        IStmt program = new CompStmt(new VarDeclStmt("b", new BoolType()),
                new CompStmt(new WhileStmt(new VarExp("b"), new VarDeclStmt("x", new IntType())),
                        new PrintStmt(new VarExp("x"))));
        assertThrows(TypeCheckException.class, () -> program.typecheck(env));
    }

    @Test
    void aVariableDeclaredInAForkIsUnknownAfterIt() {
        // int v; fork(int w); print(w)
        IStmt program = new CompStmt(new VarDeclStmt("v", new IntType()),
                new CompStmt(new ForkStmt(new VarDeclStmt("w", new IntType())),
                        new PrintStmt(new VarExp("w"))));
        assertThrows(TypeCheckException.class, () -> program.typecheck(env));
    }

    @Test
    void anErrorInsideAForkIsFound() {
        IStmt program = new ForkStmt(new PrintStmt(new ArithExp(ArithOp.ADD,
                new ValueExp(new BoolValue(true)), num(1))));
        assertThrows(TypeCheckException.class, () -> program.typecheck(env));
    }
}