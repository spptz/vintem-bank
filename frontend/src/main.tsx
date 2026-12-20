import '@fontsource-variable/public-sans'
import '@fontsource-variable/schibsted-grotesk'
import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './index.css'
import App from './App.tsx'
import { LimiteDeErro } from './components/LimiteDeErro'

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <LimiteDeErro>
      <App />
    </LimiteDeErro>
  </StrictMode>,
)
