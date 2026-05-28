import { useState, useEffect, useRef } from 'react';
import './index.css';

// Custom Collapsible AST Node Visualizer Component
function ASTNodeRenderer({ node, label = "" }) {
  const [isExpanded, setIsExpanded] = useState(true);
  
  if (!node) return null;
  
  const hasChildren = 
    (node.statements && node.statements.length > 0) ||
    (node.elements && node.elements.length > 0) ||
    (node.arguments && node.arguments.length > 0) ||
    node.left || node.right || node.value || node.condition || node.thenBranch || node.elseBranch || node.body || node.init || node.update || node.expression || node.cases;

  const toggleExpand = (e) => {
    e.stopPropagation();
    setIsExpanded(!isExpanded);
  };

  const renderVal = (val) => {
    if (val === null || val === undefined) return "null";
    if (typeof val === 'object') return null;
    return String(val);
  };

  const valStr = renderVal(node.value) || renderVal(node.name) || renderVal(node.varType) || renderVal(node.operator) || "";

  return (
    <div className="ast-node">
      <div className="ast-node-header" onClick={hasChildren ? toggleExpand : undefined}>
        {hasChildren && <span style={{ fontSize: '0.65rem', color: '#6b7280', userSelect: 'none' }}>{isExpanded ? "▼" : "▶"}</span>}
        {label && <span className="ast-node-label">{label}: </span>}
        <span className="ast-node-type">{node.type || "ASTNode"}</span>
        {valStr && <span className="ast-node-val">("{valStr}")</span>}
      </div>

      {isExpanded && hasChildren && (
        <div style={{ paddingLeft: '0.5rem' }}>
          {node.statements && node.statements.map((s, i) => <ASTNodeRenderer key={i} node={s} label={`stmt[${i}]`} />)}
          {node.elements && node.elements.map((el, i) => <ASTNodeRenderer key={i} node={el} label={`element[${i}]`} />)}
          {node.arguments && node.arguments.map((arg, i) => <ASTNodeRenderer key={i} node={arg} label={`arg[${i}]`} />)}
          
          {node.left && <ASTNodeRenderer node={node.left} label="left" />}
          {node.right && <ASTNodeRenderer node={node.right} label="right" />}
          {node.condition && <ASTNodeRenderer node={node.condition} label="condition" />}
          {node.thenBranch && <ASTNodeRenderer node={node.thenBranch} label="then" />}
          {node.elseBranch && <ASTNodeRenderer node={node.elseBranch} label="else" />}
          {node.body && !Array.isArray(node.body) && <ASTNodeRenderer node={node.body} label="body" />}
          {node.init && <ASTNodeRenderer node={node.init} label="init" />}
          {node.update && <ASTNodeRenderer node={node.update} label="update" />}
          {node.expression && <ASTNodeRenderer node={node.expression} label="expr" />}
          
          {node.cases && node.cases.map((c, i) => (
            <div key={i} className="ast-node" style={{ marginLeft: '1.25rem', borderLeft: '1px dashed rgba(255,255,255,0.1)', paddingLeft: '0.75rem' }}>
              <div className="ast-node-header">
                <span className="ast-node-type">SwitchCase</span>
              </div>
              <ASTNodeRenderer node={c.value} label="val" />
              <div className="ast-node-label" style={{ marginLeft: '1.25rem', fontSize: '0.75rem' }}>body:</div>
              {c.body && c.body.map((s, j) => <ASTNodeRenderer key={j} node={s} label={`stmt[${j}]`} />)}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

function App() {
  const [code, setCode] = useState(
`// 🌟 Welcome to the MiniLanguage Studio!
// Try typed variables, constants, arrays, functions, switches, and loops.

int limit = 5;
const PI = 3.14;

// 1. Recursive Fibonacci function
function fib(n) {
  if (n <= 1) {
    return n;
  }
  return fib(n - 1) + fib(n - 2);
}

print("Fibonacci result for 4:");
print(fib(4));

// 2. Arrays, Iteration, and Strength Reduction folding
int sum = 0;
let arr = [10, 20, 30];
for (int i = 0; i < 3; i = i + 1) {
  sum = sum + arr[i];
}
print("Sum of array elements:");
print(sum);

// 3. Switch cases and nested loops
let day = 1;
switch (day) {
  case 1:
    print("Monday");
}

/* Let's verify dead code optimization folding
   if (false) code block won't even execute in TAC! */
if (false) {
  print("This is dead code");
}
`
  );

  const [isCompiling, setIsCompiling] = useState(false);
  const [success, setSuccess] = useState(false);
  const [error, setError] = useState("");
  const [tokens, setTokens] = useState([]);
  const [ast, setAst] = useState([]);
  const [symbolTable, setSymbolTable] = useState([]);
  const [tac, setTac] = useState([]);
  const [optimizedTac, setOptimizedTac] = useState([]);
  const [debugSteps, setDebugSteps] = useState([]);
  const [output, setOutput] = useState("Click 'Compile & Run' to see the pipeline in action.\n");

  const [activeStage, setActiveStage] = useState("");
  const [activeTab, setActiveTab] = useState("ast");
  
  // Debug mode playing state
  const [isDebugMode, setIsDebugMode] = useState(false);
  const [currentDebugStep, setCurrentDebugStep] = useState(0);
  const [debugPlayInterval, setDebugPlayInterval] = useState(null);

  // Natural Language state
  const [aiPrompt, setAiPrompt] = useState("");

  // Code editor UI helper states
  const [cursorLine, setCursorLine] = useState(1);
  const [autocompleteSuggestions, setAutocompleteSuggestions] = useState([]);
  const [selectedSuggestIdx, setSelectedSuggestIdx] = useState(0);
  const [showAutocomplete, setShowAutocomplete] = useState(false);
  const [autocompleteCoords, setAutocompleteCoords] = useState({ top: 0, left: 0 });

  const editorRef = useRef(null);

  // Auto-compile list keywords
  const keywords = [
    "let", "const", "int", "float", "string", "bool", "if", "else", 
    "for", "while", "switch", "case", "function", "return", "print", 
    "true", "false"
  ];

  // Clears debug playing intervals when exiting debug mode
  useEffect(() => {
    return () => {
      if (debugPlayInterval) clearInterval(debugPlayInterval);
    };
  }, [debugPlayInterval]);

  // Handle source compile endpoint pipeline coordination
  const handleCompile = async () => {
    setIsCompiling(true);
    setError("");
    setSuccess(false);
    setIsDebugMode(false);
    if (debugPlayInterval) {
      clearInterval(debugPlayInterval);
      setDebugPlayInterval(null);
    }
    
    // Animate stage sequence
    const stages = ["Lexer", "Parser", "Semantic Analyzer", "ICG", "Optimizer", "Execution"];
    for (let i = 0; i < stages.length; i++) {
      setActiveStage(stages[i]);
      await new Promise(r => setTimeout(r, 200));
    }

    try {
      const response = await fetch("http://localhost:8080/compile", {
        method: "POST",
        headers: { "Content-Type": "text/plain" },
        body: code
      });

      if (!response.ok) throw new Error(`HTTP Error! Status: ${response.status}`);
      
      const res = await response.json();
      
      if (res.success) {
        setSuccess(true);
        setTokens(res.tokens || []);
        setAst(res.ast || []);
        setSymbolTable(res.symbolTable || []);
        setTac(res.tac || []);
        setOptimizedTac(res.optimizedTac || []);
        setDebugSteps(res.debugSteps || []);
        
        let finalOut = `> Compilation Successful.\n\n`;
        if (res.output) finalOut += `${res.output}`;
        if (res.error) finalOut += `\nRuntime Error: ${res.error}`;
        setOutput(finalOut);
      } else {
        setSuccess(false);
        setError(res.error || "Compilation failed.");
        setOutput(`> Compilation Failed.\n\nError: ${res.error}`);
      }
    } catch (err) {
      setSuccess(false);
      setError("Failed to connect to the compilation server. Is the Java backend running on port 8080?");
      setOutput(`> Connection Error.\n\nFailed to connect to compilation server.\nIs the Java backend running on port 8080?`);
      console.error(err);
    } finally {
      setIsCompiling(false);
      setActiveStage("");
    }
  };

  // Automated Natural Language compiler translate engine
  const handleAITranslate = () => {
    if (!aiPrompt.trim()) return;

    let translatedCode = "";
    const prompt = aiPrompt.toLowerCase().trim();

    if (prompt.includes("repeat print") && prompt.includes("times")) {
      // e.g. repeat print "hello" 5 times
      const timesMatch = prompt.match(/\d+/);
      const times = timesMatch ? timesMatch[0] : "5";
      let msg = "hello";
      
      const msgMatch = aiPrompt.match(/"([^"]+)"/);
      if (msgMatch) {
        msg = `"${msgMatch[1]}"`;
      } else {
        const words = aiPrompt.split(" ");
        const idx = words.findIndex(w => w === "print");
        if (idx !== -1 && idx + 1 < words.length) {
          msg = `"${words[idx + 1]}"`;
        }
      }

      translatedCode = 
`// AI Translated Loop:
for (int i = 0; i < ${times}; i = i + 1) {
  print(${msg});
}
`;
    } else if (prompt.startsWith("let") && prompt.includes("be")) {
      // e.g. let name be "Ujjwal"
      const words = aiPrompt.split(" ");
      const varName = words[1];
      const val = aiPrompt.substring(aiPrompt.indexOf("be ") + 3).trim();
      translatedCode = `let ${varName} = ${val};\n`;
    } else if (prompt.startsWith("create a function") && prompt.includes("returns")) {
      // e.g. create a function add that returns a + b
      const nameMatch = aiPrompt.match(/function\s+(\w+)/i) || prompt.match(/function\s+(\w+)/);
      const name = nameMatch ? nameMatch[1] : "compute";
      const expr = aiPrompt.substring(aiPrompt.indexOf("returns ") + 8).trim();
      translatedCode = 
`function ${name}(a, b) {
  return ${expr};
}
`;
    } else {
      translatedCode = `// AI Prompt: "${aiPrompt}" unrecognized. Try:\n// "repeat print \\"hello\\" 5 times"\n`;
    }

    setCode(prev => prev + "\n" + translatedCode);
    setAiPrompt("");
  };

  // Editor keyboard autocomplete handlers
  const handleEditorKeyDown = (e) => {
    if (showAutocomplete && autocompleteSuggestions.length > 0) {
      if (e.key === "ArrowDown") {
        e.preventDefault();
        setSelectedSuggestIdx(prev => (prev + 1) % autocompleteSuggestions.length);
      } else if (e.key === "ArrowUp") {
        e.preventDefault();
        setSelectedSuggestIdx(prev => (prev - 1 + autocompleteSuggestions.length) % autocompleteSuggestions.length);
      } else if (e.key === "Enter") {
        e.preventDefault();
        insertAutocomplete();
      } else if (e.key === "Escape") {
        setShowAutocomplete(false);
      }
    }
  };

  const handleEditorChange = (e) => {
    const val = e.target.value;
    setCode(val);

    // Dynamic autocomplete suggestion match
    const cursor = e.target.selectionStart;
    const textBeforeCursor = val.substring(0, cursor);
    const lastWordMatch = textBeforeCursor.match(/(\w+)$/);

    if (lastWordMatch) {
      const lastWord = lastWordMatch[1];
      const matches = keywords.filter(k => k.startsWith(lastWord) && k !== lastWord);
      
      if (matches.length > 0) {
        setAutocompleteSuggestions(matches);
        setSelectedSuggestIdx(0);
        setShowAutocomplete(true);

        // Get coordinates estimate of cursor line
        const lines = textBeforeCursor.split("\n");
        const curLine = lines.length;
        setCursorLine(curLine);
        setAutocompleteCoords({
          top: curLine * 20 + 15,
          left: Math.min(300, lines[lines.length - 1].length * 7 + 60)
        });
      } else {
        setShowAutocomplete(false);
      }
    } else {
      setShowAutocomplete(false);
    }
  };

  const insertAutocomplete = () => {
    const word = autocompleteSuggestions[selectedSuggestIdx];
    const cursor = editorRef.current.selectionStart;
    const textBeforeCursor = code.substring(0, cursor);
    const textAfterCursor = code.substring(cursor);
    const lastWordMatch = textBeforeCursor.match(/(\w+)$/);

    if (lastWordMatch) {
      const lastWord = lastWordMatch[1];
      const newBefore = textBeforeCursor.substring(0, textBeforeCursor.length - lastWord.length) + word;
      setCode(newBefore + textAfterCursor);
      setShowAutocomplete(false);
      setTimeout(() => {
        editorRef.current.focus();
        const newCursorPos = newBefore.length;
        editorRef.current.setSelectionRange(newCursorPos, newCursorPos);
      }, 50);
    }
  };

  // Tracker line number highlight on cursor select
  const handleEditorClickOrSelect = (e) => {
    const cursor = e.target.selectionStart;
    const textBeforeCursor = code.substring(0, cursor);
    setCursorLine(textBeforeCursor.split("\n").length);
  };

  // Step-by-Step execution debugger handlers
  const startDebugger = () => {
    if (debugSteps.length === 0) {
      setOutput("> Debugger Error: No execution trace found. Run a successful compile first!\n");
      return;
    }
    setIsDebugMode(true);
    setCurrentDebugStep(0);
  };

  const stopDebugger = () => {
    setIsDebugMode(false);
    if (debugPlayInterval) {
      clearInterval(debugPlayInterval);
      setDebugPlayInterval(null);
    }
    setOutput("> Debugger Stopped.\n");
  };

  const stepForward = () => {
    if (!isDebugMode) return;
    if (currentDebugStep < debugSteps.length - 1) {
      setCurrentDebugStep(prev => prev + 1);
    } else {
      if (debugPlayInterval) {
        clearInterval(debugPlayInterval);
        setDebugPlayInterval(null);
      }
    }
  };

  const stepBackward = () => {
    if (!isDebugMode) return;
    if (currentDebugStep > 0) {
      setCurrentDebugStep(prev => prev - 1);
    }
  };

  const playDebugger = () => {
    if (!isDebugMode) return;
    if (debugPlayInterval) {
      clearInterval(debugPlayInterval);
      setDebugPlayInterval(null);
      return;
    }

    const interval = setInterval(() => {
      stepForward();
    }, 1000);
    setDebugPlayInterval(interval);
  };

  // Active highlighted debugging lines and output snapshots tracking
  const activeDebugInfo = debugSteps[currentDebugStep] || null;

  // Sync terminal console history with debugger current steps
  const displayOutput = isDebugMode && activeDebugInfo
    ? `> Debugging step ${currentDebugStep + 1} of ${debugSteps.length}\nStatement: ${activeDebugInfo.statement}\n\n${activeDebugInfo.output}`
    : output;

  // Sync memory grid tables with debugger active step envs
  const displaySymbolTable = isDebugMode && activeDebugInfo
    ? Object.entries(activeDebugInfo.memory).map(([k, v]) => ({ name: k, type: "dynamic", scope: "Local", isConst: false, value: v }))
    : symbolTable;

  // Dynamic automatic error suggestions engine
  const parseSuggestFix = (err) => {
    if (!err) return null;
    const lower = err.toLowerCase();
    if (lower.includes("expect ';'") || lower.includes("missing ';'")) {
      return { title: "Missing Semicolon", fix: "Add a ';' at the end of the line." };
    }
    if (lower.includes("undefined variable")) {
      const match = err.match(/'(\w+)'/);
      const varName = match ? match[1] : "x";
      return { title: "Undefined Identifier", fix: `Declare variable '${varName}' using 'let ${varName} = 0;' or 'int ${varName} = 0;' before using it.` };
    }
    if (lower.includes("type mismatch")) {
      return { title: "Type Safety Mismatch", fix: "Make sure you aren't assigning text string literals to integer data types." };
    }
    if (lower.includes("duplicate declaration")) {
      const match = err.match(/'(\w+)'/);
      const varName = match ? match[1] : "x";
      return { title: "Duplicate Declaration", fix: `Rename variable '${varName}' or re-assign it directly without the type declaration prefix.` };
    }
    return { title: "Syntax Warning", fix: "Double check operators precedence matching and balanced paren braces." };
  };

  const errorFix = parseSuggestFix(error);

  // Line count numbering helpers
  const totalLines = code.split("\n").length || 1;
  const lineNumbersArray = Array.from({ length: Math.max(totalLines, 20) }, (_, i) => i + 1);

  return (
    <>
      <header className="header">
        <div className="logo-container">
          <div className="logo-icon">M</div>
          <div className="logo-text">MiniLanguage IDE</div>
        </div>
        <div style={{ display: 'flex', gap: '1.25rem', alignItems: 'center' }}>
          <div className={`status-badge ${success ? 'online' : ''}`}>
            {success ? "⬤ Compiler Online" : "⬤ Offline"}
          </div>
          <button 
            className="btn btn-primary"
            onClick={handleCompile}
            disabled={isCompiling}
          >
            {isCompiling ? "⚡ Processing..." : "▶ Compile & Run"}
          </button>
        </div>
      </header>

      {/* Compiler pipeline flow diagram */}
      <div className="pipeline-flow">
        <div className={`pipeline-stage ${activeStage === 'Lexer' || success ? 'completed' : ''} ${activeStage === 'Lexer' ? 'active' : ''}`}>Lexer</div>
        <div className="pipeline-arrow">➔</div>
        <div className={`pipeline-stage ${activeStage === 'Parser' || (success && tokens.length > 0) ? 'completed' : ''} ${activeStage === 'Parser' ? 'active' : ''}`}>Parser</div>
        <div className="pipeline-arrow">➔</div>
        <div className={`pipeline-stage ${activeStage === 'Semantic Analyzer' || (success && symbolTable.length > 0) ? 'completed' : ''} ${activeStage === 'Semantic Analyzer' ? 'active' : ''}`}>Semantic</div>
        <div className="pipeline-arrow">➔</div>
        <div className={`pipeline-stage ${activeStage === 'ICG' || (success && tac.length > 0) ? 'completed' : ''} ${activeStage === 'ICG' ? 'active' : ''}`}>ICG</div>
        <div className="pipeline-arrow">➔</div>
        <div className={`pipeline-stage ${activeStage === 'Optimizer' || (success && optimizedTac.length > 0) ? 'completed' : ''} ${activeStage === 'Optimizer' ? 'active' : ''}`}>Optimizer</div>
        <div className="pipeline-arrow">➔</div>
        <div className={`pipeline-stage ${activeStage === 'Execution' || success ? 'completed' : ''} ${activeStage === 'Execution' ? 'active' : ''}`}>Execution</div>
      </div>

      <main className="main-content">
        {/* Left Column: Glass IDE Editor + Terminal Console */}
        <section className="left-column">
          {/* AI translation input bar */}
          <div className="ai-translate-box">
            <input 
              type="text" 
              className="ai-input"
              value={aiPrompt}
              onChange={(e) => setAiPrompt(e.target.value)}
              placeholder={"✨ Try natural prompts: 'repeat print \"hello\" 5 times' ..."}
              onKeyDown={(e) => e.key === 'Enter' && handleAITranslate()}
            />
            <button className="btn btn-secondary" onClick={handleAITranslate} style={{ padding: '0.4rem 0.65rem' }}>
              Translate
            </button>
          </div>

          {/* Interactive Debug Controls */}
          {success && debugSteps.length > 0 && (
            <div className="debug-controls">
              <span style={{ fontSize: '0.75rem', fontWeight: 600, color: 'var(--accent-purple)' }}>
                {isDebugMode ? "Debugger Active" : "Interactive Debugger"}
              </span>
              <div className="debug-btn-group">
                {!isDebugMode ? (
                  <button className="btn btn-primary" onClick={startDebugger} style={{ padding: '0.25rem 0.5rem', fontSize: '0.7rem' }}>
                    🐞 Start Debug
                  </button>
                ) : (
                  <>
                    <button className="btn btn-secondary" onClick={stepBackward} disabled={currentDebugStep === 0} style={{ padding: '0.25rem 0.5rem', fontSize: '0.7rem' }}>
                      |◀
                    </button>
                    <button className="btn btn-primary" onClick={playDebugger} style={{ padding: '0.25rem 0.5rem', fontSize: '0.7rem' }}>
                      {debugPlayInterval ? "⏸ Pause" : "▶ Play"}
                    </button>
                    <button className="btn btn-secondary" onClick={stepForward} disabled={currentDebugStep === debugSteps.length - 1} style={{ padding: '0.25rem 0.5rem', fontSize: '0.7rem' }}>
                      ▶|
                    </button>
                    <button className="btn btn-secondary" onClick={stopDebugger} style={{ padding: '0.25rem 0.5rem', fontSize: '0.7rem', color: 'var(--accent-red)' }}>
                      ⏹ Stop
                    </button>
                    <span className="debug-badge">Step {currentDebugStep + 1}/{debugSteps.length}</span>
                  </>
                )}
              </div>
            </div>
          )}

          <div className="panel" style={{ flex: 1 }}>
            <div className="panel-header">
              <span>Code Editor</span>
              <span>main.mini</span>
            </div>
            
            <div className="editor-container">
              {/* Line Numbers column */}
              <div className="line-numbers">
                {lineNumbersArray.map((line) => {
                  const isCursor = !isDebugMode && line === cursorLine;
                  const isDebug = isDebugMode && activeDebugInfo && line === activeDebugInfo.line;
                  return (
                    <div 
                      key={line} 
                      className={`line-number-item ${isCursor ? 'highlight' : ''} ${isDebug ? 'highlight' : ''}`}
                      style={{ color: isDebug ? 'var(--accent-purple)' : undefined }}
                    >
                      {line}
                    </div>
                  );
                })}
              </div>

              {/* Editor area wrapper */}
              <div className="editor-wrapper">
                {/* Visual debug active line highlight */}
                {isDebugMode && activeDebugInfo && (
                  <div 
                    className="editor-line-highlight" 
                    style={{ top: `${(activeDebugInfo.line - 1) * 20}px` }}
                  />
                )}

                <textarea
                  ref={editorRef}
                  className="code-editor"
                  value={code}
                  onChange={handleEditorChange}
                  onKeyDown={handleEditorKeyDown}
                  onClick={handleEditorClickOrSelect}
                  onKeyUp={handleEditorClickOrSelect}
                  spellCheck="false"
                  placeholder="Write your minilang source code here..."
                />

                {/* Autocomplete suggestions popup */}
                {showAutocomplete && (
                  <div 
                    className="autocomplete-box"
                    style={{ top: `${autocompleteCoords.top}px`, left: `${autocompleteCoords.left}px` }}
                  >
                    {autocompleteSuggestions.map((word, idx) => (
                      <div 
                        key={idx}
                        className={`autocomplete-item ${idx === selectedSuggestIdx ? 'selected' : ''}`}
                        onClick={insertAutocomplete}
                        onMouseEnter={() => setSelectedSuggestIdx(idx)}
                      >
                        <span>{word}</span>
                        <span className="autocomplete-tag">kw</span>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            </div>

            {/* Print Console Terminal */}
            <div className="terminal-output">
              {displayOutput.split('\n').map((line, idx) => (
                <div key={idx} className={line.includes('Error') ? 'terminal-line terminal-error' : 'terminal-line'}>
                  {line && !line.startsWith('>') && !line.startsWith('Statement') && <span className="terminal-prompt">$ </span>}
                  {line}
                </div>
              ))}
            </div>
          </div>
        </section>

        {/* Right Column: Visual Compiler pipeline analytics panels */}
        <section className="right-column">
          {/* Card Warning for Compilation Errors */}
          {error && (
            <div className="error-card">
              <div className="error-title">
                <span>❌ Compilation Error Diagnostics</span>
              </div>
              <div className="error-details">{error}</div>
              {errorFix && (
                <div className="error-fix-box">
                  <div className="error-fix-title">💡 Suggested Fix ({errorFix.title})</div>
                  <div>{errorFix.fix}</div>
                </div>
              )}
            </div>
          )}

          {/* Scoped Memory variable inspection viewer */}
          {success && (
            <div className="panel">
              <div className="panel-header">Symbol Table scope inspector</div>
              <div className="symbol-table-container">
                <table className="symbol-grid">
                  <thead>
                    <tr>
                      <th>Identifier</th>
                      <th>Type</th>
                      <th>Scope</th>
                      <th>Runtime Value</th>
                    </tr>
                  </thead>
                  <tbody>
                    {displaySymbolTable.length === 0 ? (
                      <tr>
                        <td colSpan="4" style={{ color: 'var(--text-muted)', textAlign: 'center', padding: '1rem' }}>
                          No variables declared.
                        </td>
                      </tr>
                    ) : (
                      displaySymbolTable.map((sym, idx) => (
                        <tr key={idx}>
                          <td style={{ color: sym.isConst ? 'var(--accent-red)' : 'white', fontWeight: 600 }}>
                            {sym.name}
                          </td>
                          <td style={{ color: 'var(--accent-blue)' }}>{sym.type}</td>
                          <td>{sym.scope}</td>
                          <td style={{ color: 'var(--accent-yellow)', fontFamily: 'var(--font-mono)' }}>
                            {sym.value !== undefined ? String(sym.value) : "undefined"}
                          </td>
                        </tr>
                      ))
                    )}
                  </tbody>
                </table>
              </div>
            </div>
          )}

          {/* Compilation Pipeline Tabs */}
          <div className="panel" style={{ flex: 1 }}>
            <div className="panel-header">
              <span>Diagnostics</span>
              <div className="panel-tab-group">
                <button className={`panel-tab ${activeTab === 'ast' ? 'active' : ''}`} onClick={() => setActiveTab('ast')}>AST Tree</button>
                <button className={`panel-tab ${activeTab === 'tokens' ? 'active' : ''}`} onClick={() => setActiveTab('tokens')}>Token Stream</button>
                <button className={`panel-tab ${activeTab === 'tac' ? 'active' : ''}`} onClick={() => setActiveTab('tac')}>Three-Address Code</button>
              </div>
            </div>

            {/* AST Visualizer panel */}
            {activeTab === 'ast' && (
              <div className="ast-container">
                {ast.length === 0 ? (
                  <span style={{ color: 'var(--text-muted)' }}>AST not generated. Compile code first.</span>
                ) : (
                  ast.map((node, i) => (
                    <ASTNodeRenderer key={i} node={node} label={`root[${i}]`} />
                  ))
                )}
              </div>
            )}

            {/* Token Stream visualizer panel */}
            {activeTab === 'tokens' && (
              <div className="tokens-grid">
                {tokens.length === 0 ? (
                  <span style={{ color: 'var(--text-muted)' }}>Tokens stream empty.</span>
                ) : (
                  tokens.map((t, idx) => {
                    let classification = "identifier";
                    const val = t.value.toLowerCase();
                    if (keywords.includes(val)) classification = "keyword";
                    else if (["+", "-", "*", "/", "=", "==", "!=", ">", "<", ">=", "<=", "&&", "||", "!"].includes(t.value)) classification = "operator";
                    else if (t.type.includes("LIT") || t.type === "NUMBER") classification = "literal";
                    
                    return (
                      <div key={idx} className={`token-chip ${classification}`}>
                        <span className="token-type">{t.type}</span>
                        <span style={{ color: 'white', fontWeight: 600 }}>{t.value || "EOF"}</span>
                      </div>
                    );
                  })
                )}
              </div>
            )}

            {/* Three Address Code (TAC) and Optimization visualizer panel */}
            {activeTab === 'tac' && (
              <div className="tac-container">
                <div className="tac-column">
                  <div style={{ fontSize: '0.65rem', color: 'var(--text-muted)', marginBottom: '0.5rem', textTransform: 'uppercase', fontWeight: 600 }}>
                    Unoptimized Three-Address Code
                  </div>
                  <div className="tac-code-block">
                    {tac.length === 0 ? (
                      <span style={{ color: '#4b5563' }}>TAC empty.</span>
                    ) : (
                      tac.map((line, idx) => (
                        <div key={idx} className="tac-line">
                          <span className="tac-line-num">{idx * 4}:</span>
                          <span>{line}</span>
                        </div>
                      ))
                    )}
                  </div>
                </div>

                <div className="tac-column">
                  <div style={{ fontSize: '0.65rem', color: 'var(--accent-green)', marginBottom: '0.5rem', textTransform: 'uppercase', fontWeight: 600 }}>
                    Optimized Three-Address Code (Constant Folded)
                  </div>
                  <div className="tac-code-block" style={{ borderColor: 'rgba(16, 185, 129, 0.25)' }}>
                    {optimizedTac.length === 0 ? (
                      <span style={{ color: '#4b5563' }}>Optimized TAC empty.</span>
                    ) : (
                      optimizedTac.map((line, idx) => (
                        <div key={idx} className="tac-line" style={{ color: '#6ee7b7' }}>
                          <span className="tac-line-num" style={{ color: '#064e3b' }}>{idx * 4}:</span>
                          <span>{line}</span>
                        </div>
                      ))
                    )}
                  </div>
                </div>
              </div>
            )}
          </div>
        </section>
      </main>
    </>
  );
}

export default App;
