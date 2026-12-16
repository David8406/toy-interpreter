package interpreter.model.stmt;

import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.exceptions.TypeCheckException;
import interpreter.model.PrgState;
import interpreter.model.adt.IDictionary;
import interpreter.model.exp.IExp;
import interpreter.model.type.IType;
import interpreter.model.type.IntType;
import interpreter.model.type.StringType;
import interpreter.model.value.IntValue;
import interpreter.model.value.StringValue;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.Optional;

public record ReadFileStmt(IExp exp, String varName) implements IStmt {
    @Override
    public Optional<PrgState> execute(PrgState state) throws MyException {
        var symTable = state.getSymTable();
        if (!symTable.isDefined(varName))
            throw new StatementException("readFile: variable " + varName + " is not declared");
        if (!symTable.lookup(varName).getType().equals(new IntType()))
            throw new StatementException("readFile: variable " + varName + " is not of type int");

        if (!(exp.eval(symTable, state.getHeap()) instanceof StringValue fileName))
            throw new StatementException("readFile: " + exp + " is not a string");
        var fileTable = state.getFileTable();
        if (!fileTable.isDefined(fileName))
            throw new StatementException("readFile: " + fileName + " is not open");
        BufferedReader reader = fileTable.lookup(fileName);

        String line;
        try {
            line = reader.readLine();
        } catch (IOException e) {
            throw new StatementException("readFile: cannot read " + fileName + ": " + e.getMessage());
        }

        int n;
        if (line == null) {
            n = 0;
        } else {
            try {
                n = Integer.parseInt(line.strip());
            } catch (NumberFormatException e) {
                throw new StatementException("readFile: line \"" + line + "\" in "
                        + fileName + " is not an integer");
            }
        }
        symTable.update(varName, new IntValue(n));
        return Optional.empty();
    }

    @Override
    public IDictionary<String, IType> typecheck(IDictionary<String, IType> typeEnv)
            throws MyException {
        if (!exp.typecheck(typeEnv).equals(new StringType()))
            throw new TypeCheckException("the file name in " + this + " is not a string");
        if (!typeEnv.isDefined(varName))
            throw new TypeCheckException("variable " + varName + " is not declared");
        if (!typeEnv.lookup(varName).equals(new IntType()))
            throw new TypeCheckException("the variable " + varName + " in " + this + " is not an integer");
        return typeEnv;
    }

    @Override
    public String toString() { return "readFile(" + exp + ", " + varName + ")"; }
}