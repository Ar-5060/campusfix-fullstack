import { createContext, useContext, useState } from 'react'
import { USER_STORAGE_KEY } from '../api/client'

const CurrentUserContext = createContext(null)

/** Keeps the chosen demo user in state AND localStorage (so a refresh keeps you "logged in"). */
export function CurrentUserProvider({ children }) {
  const [user, setUserState] = useState(() => JSON.parse(localStorage.getItem(USER_STORAGE_KEY) || 'null'))

  const setUser = (u) => {
    if (u) localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(u))
    else localStorage.removeItem(USER_STORAGE_KEY)
    setUserState(u)
  }

  return <CurrentUserContext.Provider value={{ user, setUser }}>{children}</CurrentUserContext.Provider>
}

// eslint-disable-next-line react-refresh/only-export-components
export function useCurrentUser() {
  return useContext(CurrentUserContext)
}
