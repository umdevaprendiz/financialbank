import { useEffect, useState } from "react";
import { createPost, getFeed, toggleLike, type Post } from "../api/social";
import { ApiError } from "../api/client";
import { Avatar } from "../components/Avatar";
import { CommentIcon, HeartIcon } from "../components/Icons";
import { relativeTime } from "../lib/format";

export function FeedPage() {
  const [posts, setPosts] = useState<Post[] | null>(null);
  const [imageUrl, setImageUrl] = useState("");
  const [caption, setCaption] = useState("");
  const [previewOk, setPreviewOk] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [posting, setPosting] = useState(false);

  async function loadFeed() {
    try {
      setPosts(await getFeed());
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Erro ao carregar o feed.");
    }
  }

  useEffect(() => {
    // eslint-disable-next-line react-hooks/set-state-in-effect -- carregar o feed ao montar a página
    loadFeed();
  }, []);

  async function handlePost(e: React.FormEvent) {
    e.preventDefault();
    if (!imageUrl.trim()) return;
    setPosting(true);
    try {
      await createPost(imageUrl, caption);
      setImageUrl("");
      setCaption("");
      setPreviewOk(false);
      await loadFeed();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Erro ao publicar.");
    } finally {
      setPosting(false);
    }
  }

  async function handleLike(postId: number) {
    // Atualiza na hora e só recarrega do servidor se a requisição falhar.
    setPosts((prev) =>
      prev?.map((p) =>
        p.id === postId
          ? { ...p, likedByMe: !p.likedByMe, likeCount: p.likeCount + (p.likedByMe ? -1 : 1) }
          : p,
      ) ?? prev,
    );
    try {
      await toggleLike(postId);
    } catch {
      await loadFeed();
    }
  }

  return (
    <div className="feed-column">
      <div className="page-head">
        <h1>Feed</h1>
      </div>
      {error && <p className="error-text" role="alert">{error}</p>}

      <form onSubmit={handlePost} className="card composer">
        <div className="field">
          <label htmlFor="imageUrl">URL da foto</label>
          <input
            id="imageUrl"
            type="url"
            value={imageUrl}
            onChange={(e) => {
              setImageUrl(e.target.value);
              setPreviewOk(false);
            }}
            placeholder="https://..."
            required
          />
        </div>
        {imageUrl.trim() && (
          <img
            className={`composer-preview ${previewOk ? "" : "hidden"}`}
            src={imageUrl}
            alt="Prévia da foto"
            onLoad={() => setPreviewOk(true)}
            onError={() => setPreviewOk(false)}
          />
        )}
        <div className="field">
          <label htmlFor="caption">Legenda</label>
          <input
            id="caption"
            value={caption}
            onChange={(e) => setCaption(e.target.value)}
            placeholder="O que você quer contar?"
          />
        </div>
        <div className="composer-actions">
          <button type="submit" disabled={posting}>{posting ? "Publicando..." : "Publicar"}</button>
        </div>
      </form>

      {posts === null && !error && (
        <div className="page-loading">
          <span className="spinner" aria-label="Carregando" />
        </div>
      )}
      {posts?.length === 0 && <p className="empty-state">Ninguém postou nada ainda. Seja o primeiro!</p>}

      {posts?.map((post) => (
        <article key={post.id} className="card post-card">
          <header className="post-head">
            <Avatar name={post.authorHandle} src={post.authorAvatarUrl} size={36} />
            <div>
              <div className="post-author">@{post.authorHandle}</div>
              <div className="meta">{relativeTime(post.dateCreation)}</div>
            </div>
          </header>
          <img className="post-image" src={post.imageUrl} alt={post.caption ?? ""} loading="lazy" />
          <div className="post-actions">
            <button
              type="button"
              className={`like-btn ${post.likedByMe ? "liked" : ""}`}
              onClick={() => handleLike(post.id)}
              aria-pressed={post.likedByMe}
              aria-label={post.likedByMe ? "Descurtir" : "Curtir"}
            >
              <HeartIcon filled={post.likedByMe} size={20} />
              <span>{post.likeCount}</span>
            </button>
            <span className="post-stat">
              <CommentIcon size={19} />
              {post.commentCount}
            </span>
          </div>
          {post.caption && (
            <p className="post-caption">
              <strong>@{post.authorHandle}</strong> {post.caption}
            </p>
          )}
        </article>
      ))}
    </div>
  );
}
