import { useEffect, useState } from "react";
import { getMyProfile, updateProfile, type Profile } from "../api/social";
import { ApiError } from "../api/client";
import { Avatar } from "../components/Avatar";

export function ProfilePage() {
  const [profile, setProfile] = useState<Profile | null>(null);
  const [displayName, setDisplayName] = useState("");
  const [bio, setBio] = useState("");
  const [avatarUrl, setAvatarUrl] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);
  const [saved, setSaved] = useState(false);

  useEffect(() => {
    getMyProfile()
      .then((p) => {
        setProfile(p);
        setDisplayName(p.displayName ?? "");
        setBio(p.bio ?? "");
        setAvatarUrl(p.avatarUrl ?? "");
      })
      .catch((err) => setError(err instanceof ApiError ? err.message : "Erro ao carregar perfil."));
  }, []);

  async function handleSave(e: React.FormEvent) {
    e.preventDefault();
    setSaving(true);
    setSaved(false);
    try {
      const updated = await updateProfile({ displayName, bio, avatarUrl });
      setProfile(updated);
      setSaved(true);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Erro ao salvar perfil.");
    } finally {
      setSaving(false);
    }
  }

  if (error) return <p className="error-text" role="alert">{error}</p>;
  if (!profile) {
    return (
      <div className="page-loading">
        <span className="spinner" aria-label="Carregando" />
      </div>
    );
  }

  return (
    <div className="profile-column">
      <section className="card profile-hero">
        <div className="profile-cover" />
        <div className="profile-body">
          <Avatar name={displayName || profile.handle} src={avatarUrl || null} size={84} />
          <div className="profile-id">
            <h1>{displayName || `@${profile.handle}`}</h1>
            <div className="meta">@{profile.handle}</div>
          </div>
          <div className="profile-stat">
            <strong>{profile.postCount}</strong>
            <span>post(s)</span>
          </div>
        </div>
        {bio && <p className="profile-bio">{bio}</p>}
      </section>

      <form onSubmit={handleSave} className="card">
        <div className="card-head">
          <h2>Editar perfil</h2>
          {saved && <span className="pill positive">Salvo</span>}
        </div>
        <div className="field">
          <label htmlFor="displayName">Nome de exibição</label>
          <input id="displayName" value={displayName} onChange={(e) => { setDisplayName(e.target.value); setSaved(false); }} />
        </div>
        <div className="field">
          <label htmlFor="bio">Bio</label>
          <textarea
            id="bio"
            rows={3}
            maxLength={280}
            value={bio}
            onChange={(e) => { setBio(e.target.value); setSaved(false); }}
            placeholder="Conte um pouco sobre você"
          />
          <p className="hint-text counter">{bio.length}/280</p>
        </div>
        <div className="field">
          <label htmlFor="avatarUrl">URL da foto de perfil</label>
          <input
            id="avatarUrl"
            type="url"
            value={avatarUrl}
            onChange={(e) => { setAvatarUrl(e.target.value); setSaved(false); }}
            placeholder="https://..."
          />
        </div>
        <button type="submit" disabled={saving}>{saving ? "Salvando..." : "Salvar alterações"}</button>
      </form>
    </div>
  );
}
