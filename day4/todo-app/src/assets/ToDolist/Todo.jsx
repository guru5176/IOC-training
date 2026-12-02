import { useMemo, useState } from 'react'

const initialTasks = [
  { id: 1, title: 'task 1', completed: false },
  { id: 2, title: 'task 2', completed: false },
  { id: 3, title: 'task 3', completed: false },
  { id: 4, title: 'task 3', completed: false },
]

export default function ToDo() {
  const [tasks, setTasks] = useState(initialTasks)
  const [taskInput, setTaskInput] = useState('')
  const [searchInput, setSearchInput] = useState('')

  const completedCount = tasks.filter((task) => task.completed).length
  const pendingCount = tasks.length - completedCount
  const visibleTasks = useMemo(() => {
    const query = searchInput.trim().toLowerCase()
    return tasks.filter((task) => task.title.toLowerCase().includes(query))
  }, [searchInput, tasks])

  function addTask(event) {
    event.preventDefault()
    const title = taskInput.trim()
    if (!title) return

    setTasks((currentTasks) => [
      ...currentTasks,
      { id: Date.now(), title, completed: false },
    ])
    setTaskInput('')
  }

  function toggleTask(taskId) {
    setTasks((currentTasks) =>
      currentTasks.map((task) =>
        task.id === taskId ? { ...task, completed: !task.completed } : task,
      ),
    )
  }

  function deleteTask(taskId) {
    setTasks((currentTasks) =>
      currentTasks.filter((task) => task.id !== taskId),
    )
  }

  return (
    <main className="todo-app">
      <h1>To Do App</h1>

      <section className="task-summary" aria-label="Task summary">
        <h2>Total Task :{tasks.length}</h2>
        <h2>Total Completed Task: {completedCount}</h2>
        <h2>Total Pending Task: {pendingCount}</h2>
      </section>

      <hr />
      <label className="visually-hidden" htmlFor="task-search">
        Search tasks
      </label>
      <input
        className="task-input"
        id="task-search"
        type="search"
        placeholder="enter a search"
        value={searchInput}
        onChange={(event) => setSearchInput(event.target.value)}
      />

      <form className="add-task-form" onSubmit={addTask}>
        <label className="visually-hidden" htmlFor="new-task">
          Enter a task
        </label>
        <input
          className="task-input"
          id="new-task"
          type="text"
          placeholder="enter a task"
          value={taskInput}
          onChange={(event) => setTaskInput(event.target.value)}
        />
        <button type="submit">Add</button>
        <button type="button" onClick={() => setTasks([])}>
          Clear All
        </button>
      </form>
      <hr />

      <ul className="task-list">
        {visibleTasks.map((task) => (
          <li key={task.id}>
            <span className={task.completed ? 'completed' : undefined}>
              {task.title}
            </span>{' '}
            <button type="button" onClick={() => toggleTask(task.id)}>
              {task.completed ? 'undo' : 'completed'}
            </button>
            <button type="button" onClick={() => deleteTask(task.id)}>
              delete
            </button>
          </li>
        ))}
        {visibleTasks.length === 0 && searchInput.trim() && (
          <li className="empty-state">No matching tasks.</li>
        )}
      </ul>
    </main>
  )
}
