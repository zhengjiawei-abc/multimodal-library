const parseJson = (raw, fallback) => {
  try {
    return raw ? JSON.parse(raw) : fallback
  } catch {
    return fallback
  }
}

export const storageKey = (name, userId) => `reader_${name}_${userId || 'guest'}`

export const loadList = (name, userId) =>
  parseJson(localStorage.getItem(storageKey(name, userId)), [])

export const saveList = (name, userId, list) => {
  localStorage.setItem(storageKey(name, userId), JSON.stringify(list))
}

export const loadObject = (name, userId, fallback = {}) =>
  parseJson(localStorage.getItem(storageKey(name, userId)), fallback)

export const saveObject = (name, userId, value) => {
  localStorage.setItem(storageKey(name, userId), JSON.stringify(value))
}

export const reserveBook = (userId, book) => {
  const list = loadList('reservations', userId)
  if (list.some(item => item.bookId === book.id && item.status === 'waiting')) return false
  list.unshift({
    id: Date.now(),
    bookId: book.id,
    idForCover: book.id,
    title: book.title,
    author: book.author,
    category: book.category,
    coverUrl: book.coverUrl,
    createdAt: new Date().toISOString(),
    status: 'waiting'
  })
  saveList('reservations', userId, list)
  return true
}

export const cancelReservation = (userId, reservationId) => {
  const list = loadList('reservations', userId)
  saveList('reservations', userId, list.filter(item => item.id !== reservationId))
}

export const upsertBookNote = (userId, bookId, note) => {
  const notes = loadObject('notes', userId)
  notes[bookId] = {
    ...notes[bookId],
    ...note,
    updatedAt: new Date().toISOString()
  }
  saveObject('notes', userId, notes)
  return notes[bookId]
}

export const loadBookNotes = (userId) => loadObject('notes', userId)

export const loadPlan = (userId) => loadObject('plan', userId, {
  monthlyTarget: 4,
  focusTags: ['AI', '文学', '历史'],
  reminder: '每周至少完成 2 次阅读记录'
})

export const savePlan = (userId, plan) => saveObject('plan', userId, plan)
