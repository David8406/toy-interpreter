package interpreter.model.exp;

import interpreter.exceptions.MyException;
import interpreter.exceptions.TypeCheckException;
import interpreter.model.adt.IDictionary;
import interpreter.model.adt.MyDictionary;
import interpreter.model.type.*;
import interpreter.model.value.BoolValue;
import interpreter.model.value.IntValue;
import interpreter.model.value.StringValue;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ExpTypecheckTest {
    private final IDictionary<String, IType> env = new MyDictionary<>();

    private static IExp num(int n) { return new ValueExp(new IntValue(n)); }
    private static IExp bool(boolean b) { return new ValueExp(new BoolValue(b)); }

    @Test
    void valuesHaveTheTypeOfTheirValue() throws MyException {
        assertEquals(new IntType(), num(2).typecheck(env));
        assertEquals(new BoolType(), bool(true).typecheck(env));
        assertEquals(new StringType(), new ValueExp(new StringValue("a")).typecheck(env));
    }

    @Test
    void variableHasItsDeclaredType() throws MyException {
        env.put("v", new IntType());
        assertEquals(new IntType(), new VarExp("v").typecheck(env));
    }

    @Test
    void arithmeticIsInt() throws MyException {
        assertEquals(new IntType(), new ArithExp(ArithOp.ADD, num(2), num(3)).typecheck(env));
    }

    @Test
    void logicIsBool() throws MyException {
        assertEquals(new BoolType(), new LogicExp(LogicOp.AND, bool(true), bool(false)).typecheck(env));
    }

    @Test
    void relationalIsBool() throws MyException {
        assertEquals(new BoolType(), new RelationalExp(RelOp.LT, num(1), num(2)).typecheck(env));
    }

    @Test
    void readHeapGivesTheInnerType() throws MyException {
        env.put("a", new RefType(new RefType(new IntType())));
        IExp once = new ReadHeapExp(new VarExp("a"));
        IExp twice = new ReadHeapExp(once);
        assertEquals(new RefType(new IntType()), once.typecheck(env));
        assertEquals(new IntType(), twice.typecheck(env));
    }

    @Test
    void undeclaredVariableIsRejected() {
        assertThrows(TypeCheckException.class, () -> new VarExp("x").typecheck(env));
    }

    @Test
    void arithmeticWithABoolOperandIsRejected() {
        IExp e = new ArithExp(ArithOp.ADD, bool(true), num(1));
        assertThrows(TypeCheckException.class, () -> e.typecheck(env));
    }

    @Test
    void logicWithAnIntOperandIsRejected() {
        IExp e = new LogicExp(LogicOp.OR, bool(true), num(1));
        assertThrows(TypeCheckException.class, () -> e.typecheck(env));
    }

    @Test
    void relationalWithABoolOperandIsRejected() {
        IExp e = new RelationalExp(RelOp.LT, num(1), bool(false));
        assertThrows(TypeCheckException.class, () -> e.typecheck(env));
    }

    @Test
    void readHeapOfANonReferenceIsRejected() {
        env.put("v", new IntType());
        IExp e = new ReadHeapExp(new VarExp("v"));
        assertThrows(TypeCheckException.class, () -> e.typecheck(env));
    }
}