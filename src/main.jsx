import { StrictMode, useEffect, useMemo, useRef, useState } from 'react'
import { createRoot } from 'react-dom/client'
import './styles.css'

const LEVELS = {
  easy: { label: 'Fácil', apiDifficulty: 'Easy', clues: { 9: 46, 16: 160 } },
  medium: { label: 'Médio', apiDifficulty: 'Medium', clues: { 9: 36, 16: 130 } },
  hard: { label: 'Difícil', apiDifficulty: 'Hard', clues: { 9: 30, 16: 105 } },
  expert: { label: 'Especialista', apiDifficulty: 'Expert', clues: { 9: 25, 16: 85 } },
}

const BOARD_SIZES = { 9: '9 × 9', 16: '16 × 16' }

const BASE_SOLUTION = [
  [5, 3, 4, 6, 7, 8, 9, 1, 2], [6, 7, 2, 1, 9, 5, 3, 4, 8], [1, 9, 8, 3, 4, 2, 5, 6, 7],
  [8, 5, 9, 7, 6, 1, 4, 2, 3], [4, 2, 6, 8, 5, 3, 7, 9, 1], [7, 1, 3, 9, 2, 4, 8, 5, 6],
  [9, 6, 1, 5, 3, 7, 2, 8, 4], [2, 8, 7, 4, 1, 9, 6, 3, 5], [3, 4, 5, 2, 8, 6, 1, 7, 9],
]

function cloneGrid(grid) { return grid.map((row) => [...row]) }

function createSolution(size) {
  if (size === 9) return cloneGrid(BASE_SOLUTION)
  const solution = Array.from({ length: size }, (_, row) => (
    Array.from({ length: size }, (_, col) => ((row * 4 + Math.floor(row / 4) + col) % size) + 1)
  ))
  return solution
}

function createFallback(size, clues) {
  const solution = createSolution(size)
  const puzzle = cloneGrid(solution)
  const positions = Array.from({ length: size * size }, (_, index) => index).sort(() => Math.random() - 0.5)
  positions.slice(clues).forEach((position) => { puzzle[Math.floor(position / size)][position % size] = 0 })
  return { puzzle, solution }
}

async function fetchPuzzle(size, difficulty, fallbackClues) {
  if (size === 16) {
    const apiKey = import.meta.env.VITE_API_NINJAS_KEY
    if (!apiKey) {
      console.warn('VITE_API_NINJAS_KEY não configurada. Usando o gerador local para o 16x16.')
      return createFallback(size, fallbackClues)
    }
    try {
      const apiDifficulty = difficulty === 'Expert' ? 'hard' : difficulty.toLowerCase()
      const response = await fetch(`https://api.api-ninjas.com/v1/sudokugenerate?width=4&height=4&difficulty=${apiDifficulty}`, {
        headers: { 'X-Api-Key': apiKey },
      })
      if (!response.ok) throw new Error('Não foi possível consultar a API Ninjas')
      const data = await response.json()
      if (data.puzzle?.length === size && data.solution?.length === size) {
        return {
          puzzle: data.puzzle.map((row) => row.map((value) => value || 0)),
          solution: data.solution,
        }
      }
      throw new Error('A API Ninjas retornou um tabuleiro inválido')
    } catch (error) {
      console.warn(`${error.message}. Usando o gerador local para o 16x16.`)
    }
    return createFallback(size, fallbackClues)
  }
  try {
    const query = encodeURIComponent('{newboard(limit:5){grids{value,solution,difficulty}}}')
    const response = await fetch(`https://sudoku-api.vercel.app/api/dosuku?query=${query}`)
    if (!response.ok) throw new Error('Não foi possível consultar a API')
    const data = await response.json()
    const grids = data.newboard?.grids || []
    const matchingGrid = grids.find((grid) => grid.difficulty === difficulty) || grids[Math.floor(Math.random() * grids.length)]
    if (matchingGrid?.value?.length === size && matchingGrid.solution?.length === size) {
      return { puzzle: matchingGrid.value, solution: matchingGrid.solution }
    }
  } catch (error) {
    console.warn('Não foi possível carregar um puzzle da API:', error.message)
  }
  return createFallback(size, fallbackClues)
}

function isValidMove(grid, row, col, value, size) {
  if (!value) return true
  for (let index = 0; index < size; index += 1) {
    if (index !== col && grid[row][index] === value) return false
    if (index !== row && grid[index][col] === value) return false
  }
  const regionSize = Math.sqrt(size)
  const startRow = Math.floor(row / regionSize) * regionSize
  const startCol = Math.floor(col / regionSize) * regionSize
  for (let r = startRow; r < startRow + regionSize; r += 1) {
    for (let c = startCol; c < startCol + regionSize; c += 1) {
      if ((r !== row || c !== col) && grid[r][c] === value) return false
    }
  }
  return true
}

function App() {
  const [level, setLevel] = useState('easy')
  const [boardSize, setBoardSize] = useState(9)
  const [game, setGame] = useState(() => createFallback(9, LEVELS.easy.clues[9]))
  const [grid, setGrid] = useState(() => cloneGrid(game.puzzle))
  const [selected, setSelected] = useState(null)
  const [selectedNumber, setSelectedNumber] = useState(null)
  const [seconds, setSeconds] = useState(0)
  const [loading, setLoading] = useState(false)
  const [message, setMessage] = useState('Escolha uma casa para começar')
  const [mistakes, setMistakes] = useState(0)
  const [hints, setHints] = useState(0)
  const pendingKey = useRef('')
  const pendingKeyTimer = useRef(null)

  useEffect(() => {
    const timer = setInterval(() => setSeconds((value) => value + 1), 1000)
    return () => clearInterval(timer)
  }, [])

  const currentLevel = LEVELS[level]
  const isComplete = useMemo(() => grid.every((row, rowIndex) => row.every((value, colIndex) => value === game.solution[rowIndex][colIndex])), [grid, game.solution])
  const filled = grid.flat().filter(Boolean).length

  async function newGame(nextLevel = level, nextSize = boardSize) {
    setLoading(true)
    setMessage('Preparando um novo desafio...')
    const nextGame = await fetchPuzzle(nextSize, LEVELS[nextLevel].apiDifficulty, LEVELS[nextLevel].clues[nextSize] || 0)
    setGame(nextGame)
    setGrid(cloneGrid(nextGame.puzzle))
    setLevel(nextLevel)
    setBoardSize(nextSize)
    setSelected(null)
    setSelectedNumber(null)
    setSeconds(0)
    setMistakes(0)
    setHints(0)
    setMessage('Escolha uma casa para começar')
    setLoading(false)
  }

  function selectCell(row, col) {
    setSelected({ row, col })
    setSelectedNumber(game.puzzle[row][col] || grid[row][col] || null)
    setMessage(game.puzzle[row][col] ? 'Essa casa faz parte do desafio' : `Casa ${row + 1}, ${col + 1} selecionada`)
  }

  function enterValue(value) {
    setSelectedNumber(value)
    if (!selected) { setMessage('Selecione uma casa vazia primeiro'); return }
    const { row, col } = selected
    if (game.puzzle[row][col]) { setMessage('As casas iniciais não podem ser alteradas'); return }
    if (!isValidMove(grid, row, col, value, boardSize)) {
      setMistakes((current) => current + 1)
      setMessage('Esse número já aparece na linha, coluna ou bloco')
      return
    }
    const nextGrid = cloneGrid(grid)
    nextGrid[row][col] = value
    setGrid(nextGrid)
    setMessage(nextGrid.every((line, r) => line.every((number, c) => number === game.solution[r][c])) ? 'Parabéns! Você resolveu o Sudoku.' : 'Boa escolha. Continue assim.')
  }

  function useHint() {
    if (!selected) {
      setMessage('Selecione uma casa vazia para receber uma dica')
      return
    }
    const { row, col } = selected
    if (game.puzzle[row][col]) {
      setMessage('As casas iniciais já têm o número correto')
      return
    }
    const value = game.solution[row][col]
    const nextGrid = cloneGrid(grid)
    nextGrid[row][col] = value
    setGrid(nextGrid)
    setSelectedNumber(value)
    setHints((current) => current + 1)
    setMessage(`Dica usada: o número correto é ${formatValue(value)}`)
  }

  function changeBoardSize(size) {
    newGame(level, size)
  }

  function formatValue(value) {
    return String(value)
  }

  function valueFromKey(key) {
    if (key >= '1' && key <= '9') return Number(key)
    return null
  }

  function clearCell() {
    if (!selected || game.puzzle[selected.row][selected.col]) return
    setSelectedNumber(null)
    const nextGrid = cloneGrid(grid)
    nextGrid[selected.row][selected.col] = 0
    setGrid(nextGrid)
    setMessage('Casa limpa')
  }

  useEffect(() => {
    function handleKey(event) {
      if (boardSize === 16 && /^[0-9]$/.test(event.key)) {
        event.preventDefault()
        const nextKey = `${pendingKey.current}${event.key}`
        if (nextKey === '1') {
          pendingKey.current = nextKey
          pendingKeyTimer.current = setTimeout(() => {
            pendingKey.current = ''
            enterValue(1)
          }, 500)
          return
        }
        if (nextKey.length === 2 && nextKey >= '10' && nextKey <= '16') {
          clearTimeout(pendingKeyTimer.current)
          pendingKey.current = ''
          enterValue(Number(nextKey))
          return
        }
        pendingKey.current = ''
      }
      const value = valueFromKey(event.key)
      if (value) {
        event.preventDefault()
        enterValue(value)
      }
      if (event.key === 'Backspace' || event.key === 'Delete') {
        event.preventDefault()
        clearCell()
      }
    }
    window.addEventListener('keydown', handleKey)
    return () => window.removeEventListener('keydown', handleKey)
  }, [selected, grid, game, boardSize])

  return (
    <main className="app-shell">
      <header className="topbar">
        <a className="brand" href="/" aria-label=" início"><span className="brand-mark">9</span><span><b>Sudoku</b></span></a>
        <div className="topbar-note"><span className="live-dot" /> jogo em andamento</div>
      </header>

      <section className="hero">
        <div className="hero-copy"><h1>Sudoku</h1></div>
        <div className="hero-mark" aria-label="Tamanhos disponíveis"><span>9</span><span>×</span><span>16</span></div>
      </section>

      <section className="game-layout">
        <div className="board-column">
          <div className="game-meta"><div><span className="meta-label">nível atual </span><strong>{currentLevel.label} · {BOARD_SIZES[boardSize]}</strong></div><div className="progress-copy"><span>{filled}/{boardSize * boardSize} preenchidas</span><span style={{ color: mistakes > 0 ? 'red' : 'inherit' }}>{mistakes} {mistakes === 1 ? 'erro' : 'erros'} · {hints} {hints === 1 ? 'dica' : 'dicas'}</span></div></div>
          <div className={`sudoku-board board-${boardSize} ${loading ? 'is-loading' : ''}`} style={{ '--board-size': boardSize }} aria-label={`Tabuleiro de Sudoku ${BOARD_SIZES[boardSize]}`}>
            {grid.map((row, rowIndex) => row.map((value, colIndex) => {
              const fixed = Boolean(game.puzzle[rowIndex][colIndex])
              const active = selected?.row === rowIndex && selected?.col === colIndex
              const regionSize = Math.sqrt(boardSize)
              const related = selected && (selected.row === rowIndex || selected.col === colIndex || (Math.floor(selected.row / regionSize) === Math.floor(rowIndex / regionSize) && Math.floor(selected.col / regionSize) === Math.floor(colIndex / regionSize)))
              const same = selected && value && grid[selected.row][selected.col] === value
              const highlighted = selectedNumber && value === selectedNumber
              return <button key={`${rowIndex}-${colIndex}`} className={`cell ${fixed ? 'fixed' : 'editable'} ${active ? 'active' : ''} ${related ? 'related' : ''} ${same ? 'same' : ''} ${highlighted ? 'highlighted' : ''} ${rowIndex % regionSize === regionSize - 1 ? 'section-bottom' : ''} ${colIndex % regionSize === regionSize - 1 ? 'section-right' : ''}`} onClick={() => selectCell(rowIndex, colIndex)} aria-label={`Linha ${rowIndex + 1}, coluna ${colIndex + 1}, ${value ? formatValue(value) : 'vazia'}`}>{value ? formatValue(value) : ''}</button>
            }))}
          </div>
          <div className="status-line"><span className="status-icon">{isComplete ? '✓' : 'i'}</span><span>{isComplete ? 'Partida concluída com sucesso' : message}</span></div>
        </div>

        <aside className="side-panel">
          <div className="panel-section"><p className="section-kicker">sua partida</p><div className="timer"><span className="timer-icon">◷</span><strong>{String(Math.floor(seconds / 60)).padStart(2, '0')}:{String(seconds % 60).padStart(2, '0')}</strong><span>tempo</span></div></div>
          <div className="panel-section"><p className="section-kicker">tamanho</p><div className="size-list">{Object.entries(BOARD_SIZES).map(([size, label]) => <button key={size} className={`size-option ${boardSize === Number(size) ? 'chosen' : ''}`} onClick={() => changeBoardSize(Number(size))}>{label}</button>)}</div></div>
          <div className="panel-section"><p className="section-kicker">escolha o nível</p><div className="level-list">{Object.entries(LEVELS).map(([key, item]) => <button key={key} className={`level-option ${level === key ? 'chosen' : ''}`} onClick={() => newGame(key)}><span className="level-radio">{level === key ? '●' : '○'}</span><span><b>{item.label}</b><small>{item.note}</small></span></button>)}</div></div>
          <div className="side-actions"><button className="hint-button" onClick={useHint} disabled={loading}>✦ mostrar dica</button><button className="new-game" onClick={() => newGame()} disabled={loading}><span>↻</span>{loading ? 'carregando...' : 'novo jogo'}</button></div>
        </aside>
      </section>
      <section className="number-pad"><div className="pad-label"><span className="section-kicker">números</span><small>{boardSize === 16 ? 'use 1–16 no teclado' : 'use as teclas 1–9'}</small></div><div className="numbers">{Array.from({ length: boardSize }, (_, index) => index + 1).map((number) => <button key={number} className={selectedNumber === number ? 'number-active' : ''} onClick={() => enterValue(number)} aria-pressed={selectedNumber === number}>{formatValue(number)}</button>)}<button className="erase" onClick={clearCell}>⌫ <span>apagar</span></button></div></section>
    </main>
  )
}

createRoot(document.getElementById('root')).render(<StrictMode><App /></StrictMode>)