package interpreter.model.stmt;

import interpreter.exceptions.MyException;
import interpreter.exceptions.TypeCheckException;
import interpreter.model.adt.IDictionary;
import interpreter.model.adt.MyDictionary;
import interpreter.model.exp.*;
import interpreter.model.type.BoolType;
import interpreter.model.type.IType;
import interpreter.model.type.IntType;
import interpreter.model.type.RefType;
import interpreter.model.value.BoolValue;
import interpreter.model.value.IntValue;
import interpreter.model.value.StringValue;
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


    private static final IType REF_INT = new RefType(new IntType());

    @Test
    void newOfTheRightTypeIsAccepted() throws MyException {
        // Ref int v; new(v, 20)
        IStmt program = new CompStmt(new VarDeclStmt("v", REF_INT),
                new NewStmt("v", num(20)));
        program.typecheck(env);
    }

    @Test
    void newOfTheWrongTypeIsRejected() {
        // Ref int v; new(v, true)
        IStmt program = new CompStmt(new VarDeclStmt("v", REF_INT),
                new NewStmt("v", new ValueExp(new BoolValue(true))));
        assertThrows(TypeCheckException.class, () -> program.typecheck(env));
    }

    @Test
    void newOnAVariableThatIsNotAReferenceIsRejected() {
        // int v; new(v, 5)
        IStmt program = new CompStmt(new VarDeclStmt("v", new IntType()),
                new NewStmt("v", num(5)));
        assertThrows(TypeCheckException.class, () -> program.typecheck(env));
    }

    @Test
    void newWithAReferenceToAReferenceIsAccepted() throws MyException {
        // Ref int v; Ref Ref int a; new(a, v)
        IStmt program = new CompStmt(new VarDeclStmt("v", REF_INT),
                new CompStmt(new VarDeclStmt("a", new RefType(REF_INT)),
                        new NewStmt("a", new VarExp("v"))));
        program.typecheck(env);
    }

    @Test
    void writeHeapOfTheWrongTypeIsRejected() {
        // Ref int v; wH(v, true)
        IStmt program = new CompStmt(new VarDeclStmt("v", REF_INT),
                new WriteHeapStmt("v", new ValueExp(new BoolValue(true))));
        assertThrows(TypeCheckException.class, () -> program.typecheck(env));
    }

    @Test
    void openRFileOfANonStringIsRejected() {
        // openRFile(5)
        IStmt program = new OpenRFileStmt(num(5));
        assertThrows(TypeCheckException.class, () -> program.typecheck(env));
    }

    @Test
    void closeRFileOfANonStringIsRejected() {
        // closeRFile(true)
        IStmt program = new CloseRFileStmt(new ValueExp(new BoolValue(true)));
        assertThrows(TypeCheckException.class, () -> program.typecheck(env));
    }

    @Test
    void readFileIntoAnIntVariableIsAccepted() throws MyException {
        // int c; readFile("test.in", c)
        IStmt program = new CompStmt(new VarDeclStmt("c", new IntType()),
                new ReadFileStmt(new ValueExp(new StringValue("test.in")), "c"));
        program.typecheck(env);
    }

    @Test
    void readFileIntoANonIntVariableIsRejected() {
        // bool b; readFile("test.in", b)
        IStmt program = new CompStmt(new VarDeclStmt("b", new BoolType()),
                new ReadFileStmt(new ValueExp(new StringValue("test.in")), "b"));
        assertThrows(TypeCheckException.class, () -> program.typecheck(env));
    }
}