import { useEffect, useState } from 'react';
import axiosInstance from '../api/axiosInstance';

interface User {
  id: number;
  email: string;
  name: string;
  profileImageUrl: string | null;
  provider: string;
  role: string;
}

export default function AdminPage() {
  const [users, setUsers] = useState<User[]>([]);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    axiosInstance.get('/api/admin/users')
      .then((response) => setUsers(response.data))
      .catch((err) => {
        if (err.response?.status === 403) {
          setError('Access denied. ROLE_ADMIN required.');
        } else {
          setError('Failed to load users.');
        }
      });
  }, []);

  return (
    <div className="admin-page">
      <h1>Admin Panel</h1>
      <p className="admin-subtitle">
        This page is only accessible to users with <code>ROLE_ADMIN</code>.
        Protected by both URL-level and method-level security (<code>@PreAuthorize</code>).
      </p>

      {error && <div className="error-message">{error}</div>}

      <div className="users-table-wrapper">
        <table className="users-table">
          <thead>
            <tr>
              <th>ID</th>
              <th>Name</th>
              <th>Email</th>
              <th>Provider</th>
              <th>Role</th>
            </tr>
          </thead>
          <tbody>
            {users.map((user) => (
              <tr key={user.id}>
                <td>{user.id}</td>
                <td>{user.name}</td>
                <td>{user.email}</td>
                <td>
                  <span className="badge badge-provider">{user.provider}</span>
                </td>
                <td>
                  <span className={`badge ${user.role === 'ROLE_ADMIN' ? 'badge-admin' : 'badge-user'}`}>
                    {user.role}
                  </span>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
