import { StrictMode, useEffect, useMemo, useState } from 'react'
import { createRoot } from 'react-dom/client'
import './styles.css'

const LEVELS = {
  easy: { label: 'Fácil', clues: 46, note: 'Para começar sem pressa' },
  medium: { label: 'Médio', clues: 36, note: 'Um desafio equilibrado' },
  hard: { label: 'Difícil', clues: 30, note: 'Exige mais atenção' },
  expert: { label: 'Especialista', clues: 25, note: 'Para quem gosta de ir longe' },
}

const BASE_SOLUTION = [
  [5, 3, 4, 6, 7, 8, 9, 1, 2], [6, 7, 2, 1, 9, 5, 3, 4, 8], [1, 9, 8, 3, 4, 2, 5, 6, 7],
  [8, 5, 9, 7, 6, 1, 4, 2, 3], [4, 2, 6, 8, 5, 3, 7, 9, 1], [7, 1, 3, 9, 2, 4, 8, 5, 6],
  [9, 6, 1, 5, 3, 7, 2, 8, 4], [2, 8, 7, 4, 1, 9, 6, 3, 5], [3, 4, 5, 2, 8, 6, 1, 7, 9],
]

function cloneGrid(grid) { return grid.map((row) => [...row]) }

function createFallback(clues) {
  const solution = cloneGrid(BASE_SOLUTION)
  const puzzle = cloneGrid(solution)
  const positions = Array.from({ length: 81 }, (_, index) => index).sort(() => Math.random() - 0.5)
  positions.slice(clues).forEach((position) => { puzzle[Math.floor(position / 9)][position % 9] = 0 })
  return { puzzle, solution }
}

async function fetchPuzzle(clues) {
  try {
    const response = await fetch('https://sudoku-api.vercel.app/api/dosuku')
    if (!response.ok) throw new Error('API unavailable')
    const data = await response.json()
    const puzzle = data.newboard.grids[0].value
    const solution = data.newboard.grids[0].solution
    if (puzzle?.length === 9 && solution?.length === 9) {
      const positions = Array.from({ length: 81 }, (_, index) => index).sort(() => Math.random() - 0.5)
      const trimmed = puzzle.map((row) => [...row])
      const filled = positions.filter((position) => trimmed[Math.floor(position / 9)][position % 9] !== 0)
      filled.slice(clues).forEach((position) => { trimmed[Math.floor(position / 9)][position % 9] = 0 })
      return { puzzle: trimmed, solution }
    }
  } catch { /* The local generator keeps the game available offline. */ }
  return createFallback(clues)
}

function isValidMove(grid, row, col, value) {
  if (!value) return true
  for (let index = 0; index < 9; index += 1) {
    if (index !== col && grid[row][index] === value) return false
    if (index !== row && grid[index][col] === value) return false
  }
  const startRow = Math.floor(row / 3) * 3
  const startCol = Math.floor(col / 3) * 3
  for (let r = startRow; r < startRow + 3; r += 1) {
    for (let c = startCol; c < startCol + 3; c += 1) {
      if ((r !== row || c !== col) && grid[r][c] === value) return false
    }
  }
  return true
}

function App() {
  const [level, setLevel] = useState('easy')
  const [game, setGame] = useState(() => createFallback(LEVELS.easy.clues))
  const [grid, setGrid] = useState(() => cloneGrid(game.puzzle))
  const [selected, setSelected] = useState(null)
  const [selectedNumber, setSelectedNumber] = useState(null)
  const [seconds, setSeconds] = useState(0)
  const [loading, setLoading] = useState(false)
  const [message, setMessage] = useState('Escolha uma casa para começar')
  const [mistakes, setMistakes] = useState(0)

  useEffect(() => {
    const timer = setInterval(() => setSeconds((value) => value + 1), 1000)
    return () => clearInterval(timer)
  }, [])

  const currentLevel = LEVELS[level]
  const isComplete = useMemo(() => grid.every((row, rowIndex) => row.every((value, colIndex) => value === game.solution[rowIndex][colIndex])), [grid, game.solution])
  const filled = grid.flat().filter(Boolean).length

  async function newGame(nextLevel = level) {
    setLoading(true)
    setMessage('Preparando um novo desafio...')
    const nextGame = await fetchPuzzle(LEVELS[nextLevel].clues)
    setGame(nextGame)
    setGrid(cloneGrid(nextGame.puzzle))
    setLevel(nextLevel)
    setSelected(null)
    setSelectedNumber(null)
    setSeconds(0)
    setMistakes(0)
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
    if (!isValidMove(grid, row, col, value)) {
      setMistakes((current) => current + 1)
      setMessage('Esse número já aparece na linha, coluna ou bloco')
      return
    }
    const nextGrid = cloneGrid(grid)
    nextGrid[row][col] = value
    setGrid(nextGrid)
    setMessage(nextGrid.every((line, r) => line.every((number, c) => number === game.solution[r][c])) ? 'Parabéns! Você resolveu o Sudoku.' : 'Boa escolha. Continue assim.')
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
      if (event.key >= '1' && event.key <= '9') {
        event.preventDefault()
        enterValue(Number(event.key))
      }
      if (event.key === 'Backspace' || event.key === 'Delete') {
        event.preventDefault()
        clearCell()
      }
    }
    window.addEventListener('keydown', handleKey)
    return () => window.removeEventListener('keydown', handleKey)
  })

  return (
    <main className="app-shell">
      <header className="topbar">
        <a className="brand" href="/" aria-label=" início"><span className="brand-mark">9</span><span><b>Sudoku</b></span></a>
        <div className="topbar-note"><span className="live-dot" /> partida local ativa</div>
      </header>

      <section className="hero">
        <div><p className="eyebrow">pausa para pensar</p><h1>Um número de cada vez.</h1><p className="hero-copy">Encontre o ritmo entre lógica e intuição. Seu próximo movimento está em algum lugar do tabuleiro.</p></div>
        <div className="hero-mark" aria-hidden="true"><span>4</span><span>7</span><span>2</span></div>
      </section>

      <section className="game-layout">
        <div className="board-column">
          <div className="game-meta"><div><span className="meta-label">nível atual</span><strong>{currentLevel.label}</strong></div><div className="progress-copy"><span>{filled}/81 preenchidas</span><span>{mistakes} {mistakes === 1 ? 'erro' : 'erros'}</span></div></div>
          <div className={`sudoku-board ${loading ? 'is-loading' : ''}`} aria-label="Tabuleiro de Sudoku">
            {grid.map((row, rowIndex) => row.map((value, colIndex) => {
              const fixed = Boolean(game.puzzle[rowIndex][colIndex])
              const active = selected?.row === rowIndex && selected?.col === colIndex
              const related = selected && (selected.row === rowIndex || selected.col === colIndex || (Math.floor(selected.row / 3) === Math.floor(rowIndex / 3) && Math.floor(selected.col / 3) === Math.floor(colIndex / 3)))
              const same = selected && value && grid[selected.row][selected.col] === value
              const highlighted = selectedNumber && value === selectedNumber
              return <button key={`${rowIndex}-${colIndex}`} className={`cell ${fixed ? 'fixed' : 'editable'} ${active ? 'active' : ''} ${related ? 'related' : ''} ${same ? 'same' : ''} ${highlighted ? 'highlighted' : ''} ${rowIndex % 3 === 2 ? 'section-bottom' : ''} ${colIndex % 3 === 2 ? 'section-right' : ''}`} onClick={() => selectCell(rowIndex, colIndex)} aria-label={`Linha ${rowIndex + 1}, coluna ${colIndex + 1}, ${value || 'vazia'}`}>{value || ''}</button>
            }))}
          </div>
          <div className="status-line"><span className="status-icon">{isComplete ? '✓' : 'i'}</span><span>{isComplete ? 'Partida concluída com sucesso' : message}</span></div>
        </div>

        <aside className="side-panel">
          <div className="panel-section"><p className="section-kicker">sua partida</p><div className="timer"><span className="timer-icon">◷</span><strong>{String(Math.floor(seconds / 60)).padStart(2, '0')}:{String(seconds % 60).padStart(2, '0')}</strong><span>tempo</span></div></div>
          <div className="panel-section"><p className="section-kicker">escolha o nível</p><div className="level-list">{Object.entries(LEVELS).map(([key, item]) => <button key={key} className={`level-option ${level === key ? 'chosen' : ''}`} onClick={() => newGame(key)}><span className="level-radio">{level === key ? '●' : '○'}</span><span><b>{item.label}</b><small>{item.note}</small></span></button>)}</div></div>
          <button className="new-game" onClick={() => newGame()} disabled={loading}><span>↻</span>{loading ? 'carregando...' : 'novo jogo'}</button>
          <div className="panel-tip"><span>✦</span><p><b>Dica rápida</b><br />Comece pelos blocos com mais números preenchidos. Eles revelam mais possibilidades.</p></div>
        </aside>
      </section>

      <section className="number-pad"><div className="pad-label"><span className="section-kicker">selecione um número</span><small>ou use as teclas 1–9</small></div><div className="numbers">{[1, 2, 3, 4, 5, 6, 7, 8, 9].map((number) => <button key={number} className={selectedNumber === number ? 'number-active' : ''} onClick={() => enterValue(number)} aria-pressed={selectedNumber === number}>{number}</button>)}<button className="erase" onClick={clearCell}>⌫ <span>apagar</span></button></div></section>
      <footer><span>feito para jogar devagar</span><span>regras clássicas · 9 × 9</span></footer>
    </main>
  )
}

createRoot(document.getElementById('root')).render(<StrictMode><App /></StrictMode>)