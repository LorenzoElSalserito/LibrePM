import { useTranslation } from "react-i18next";
import Logo from "../assets/brand-mark.png";

/**
 * Transition screen inside the app (sign-out, reload, waiting for the backend).
 * Same look as the desktop splash: the rail colour, the logo on its white tile, a short status line.
 */
export default function SplashScreen({ message }) {
    const { t } = useTranslation();
    return (
        <div className="lp-transition">
            <img className="lp-transition-mark" src={Logo} alt="" />
            <p className="lp-transition-name">LibrePM</p>
            <span className="lp-transition-loader" aria-hidden="true" />
            <p className="lp-transition-status" role="status">{message || t("Loading...")}</p>
        </div>
    );
}
