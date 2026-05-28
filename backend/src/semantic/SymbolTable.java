package semantic;

import java.util.HashMap;
import java.util.Map;

public class SymbolTable {
    private final SymbolTable parent;
    private final Map<String, Symbol> symbols = new HashMap<>();

    public SymbolTable(SymbolTable parent) {
        this.parent = parent;
    }

    public SymbolTable getParent() {
        return parent;
    }

    public void define(Symbol symbol) {
        symbols.put(symbol.name, symbol);
    }

    public boolean lookupLocal(String name) {
        return symbols.containsKey(name);
    }

    public Symbol lookup(String name) {
        if (symbols.containsKey(name)) {
            return symbols.get(name);
        }
        if (parent != null) {
            return parent.lookup(name);
        }
        return null;
    }

    public Map<String, Symbol> getSymbols() {
        return symbols;
    }
}
