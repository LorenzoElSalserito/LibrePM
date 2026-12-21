import { Component } from 'react';
import i18n from '../i18n.js';

/** A page that fails shows why and lets the person try again, without taking the rest of the app down. */
export default class PageErrorBoundary extends Component {
    state = { error: null };
    static getDerivedStateFromError(error) { return { error }; }
    componentDidCatch(error, info) { console.error('[LibrePM page]', error, info); }
    render() {
        if (!this.state.error) return this.props.children;
        return <section className="card m-4 p-4" role="alert">
            <h2>{i18n.t('Page not available')}</h2>
            <p>{this.state.error.message}</p>
            <button type="button" className="btn btn-primary align-self-start" onClick={() => this.setState({ error: null })}>{i18n.t('Try again')}</button>
        </section>;
    }
}
