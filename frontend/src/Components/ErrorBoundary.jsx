import { Component } from 'react';

export default class ErrorBoundary extends Component {
  state = { hasError: false };

  static getDerivedStateFromError() {
    return { hasError: true };
  }

  componentDidCatch(error, info) {
    console.error('UI error:', error, info);
  }

  render() {
    if (this.state.hasError) {
      return (
        <div className="card center">
          <h2>Something went wrong</h2>
          <p className="muted">An unexpected error occurred. Try again, or go back to the home page.</p>
          <button className="btn" onClick={() => window.location.assign('/')}>Back to home</button>
        </div>
      );
    }
    return this.props.children;
  }
}