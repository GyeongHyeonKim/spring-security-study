import { useAuth } from '../context/AuthContext';

export default function DashboardPage() {
  const { user } = useAuth();

  if (!user) return null;

  return (
    <div className="dashboard-page">
      <h1>Dashboard</h1>

      <div className="user-card">
        <div className="user-card-header">
          {user.profileImageUrl ? (
            <img
              src={user.profileImageUrl}
              alt={user.name}
              className="user-avatar"
            />
          ) : (
            <div className="user-avatar-placeholder">
              {user.name.charAt(0).toUpperCase()}
            </div>
          )}
          <div>
            <h2>{user.name}</h2>
            <p className="user-email">{user.email}</p>
          </div>
        </div>

        <div className="user-details">
          <div className="detail-row">
            <span className="detail-label">User ID</span>
            <span className="detail-value">{user.id}</span>
          </div>
          <div className="detail-row">
            <span className="detail-label">Provider</span>
            <span className="detail-value badge badge-provider">{user.provider}</span>
          </div>
          <div className="detail-row">
            <span className="detail-label">Role</span>
            <span className={`detail-value badge ${user.role === 'ROLE_ADMIN' ? 'badge-admin' : 'badge-user'}`}>
              {user.role}
            </span>
          </div>
        </div>
      </div>

      <div className="info-card">
        <h3>Authentication Info</h3>
        <p>You are authenticated via <strong>{user.provider}</strong> OAuth2.</p>
        <p>Your JWT tokens are stored in localStorage and automatically attached to API requests.</p>
        <p>Access Token expires in 15 minutes. Refresh Token expires in 7 days.</p>
      </div>
    </div>
  );
}
