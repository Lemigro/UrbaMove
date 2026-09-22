import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { Estrutura } from './componentes/Estrutura'
import { Toasts } from './componentes/Toasts'
import { ProvedorIdentidade } from './contexto/Identidade'
import { PaginaEntrada } from './paginas/PaginaEntrada'
import { PaginaExplorar } from './paginas/PaginaExplorar'
import { PaginaImpacto } from './paginas/PaginaImpacto'
import { PaginaInicio } from './paginas/PaginaInicio'
import { PaginaNavegar } from './paginas/PaginaNavegar'
import { PaginaOds } from './paginas/PaginaOds'
import { PaginaPlanejar } from './paginas/PaginaPlanejar'
import { PaginaTransparencia } from './paginas/PaginaTransparencia'

export default function Aplicativo() {
  return (
    <BrowserRouter>
      <ProvedorIdentidade>
        <Toasts />
        <Routes>
          <Route path="entrar" element={<PaginaEntrada />} />
          <Route element={<Estrutura />}>
            <Route index element={<PaginaInicio />} />
            <Route path="planejar" element={<PaginaPlanejar />} />
            <Route path="navegar" element={<PaginaNavegar />} />
            <Route path="explorar" element={<PaginaExplorar />} />
            <Route path="impacto" element={<PaginaImpacto />} />
            <Route path="ods" element={<PaginaOds />} />
            <Route path="transparencia" element={<PaginaTransparencia />} />
            <Route path="*" element={<Navigate to="/" replace />} />
          </Route>
        </Routes>
      </ProvedorIdentidade>
    </BrowserRouter>
  )
}
