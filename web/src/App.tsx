import { RouterProvider } from 'react-router-dom';
import { AuthProvider } from '@/context/AuthContext';
import { RecProvider } from '@/context/RecContext';
import { router } from '@/router';

function App() {
  return (
    <AuthProvider>
      <RecProvider>
        <RouterProvider router={router} />
      </RecProvider>
    </AuthProvider>
  );
}

export default App;
