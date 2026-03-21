import { RouterProvider } from 'react-router-dom';
import { AuthProvider } from '@/context/AuthContext';
import { RecProvider } from '@/context/RecContext';
import { NotificationProvider } from '@/context/NotificationContext';
import { router } from '@/router';

function App() {
  return (
    <AuthProvider>
      <RecProvider>
        <NotificationProvider>
          <RouterProvider router={router} />
        </NotificationProvider>
      </RecProvider>
    </AuthProvider>
  );
}

export default App;
