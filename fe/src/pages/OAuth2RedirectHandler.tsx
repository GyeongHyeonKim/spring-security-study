import { useEffect } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export default function OAuth2RedirectHandler() {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const { login } = useAuth();

  useEffect(() => {
    const accessToken = searchParams.get('accessToken');

    if (accessToken) {
      login(accessToken).then(() => {
        navigate('/dashboard', { replace: true });
      });
    } else {
      navigate('/login?error=Token not received', { replace: true });
    }
  }, [searchParams, login, navigate]);

  return (
    <div className="loading">
      Processing login...
    </div>
  );
}
