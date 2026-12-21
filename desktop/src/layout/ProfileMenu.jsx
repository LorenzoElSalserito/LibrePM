import { useState, useRef, useEffect } from "react";

/**
 * ProfileMenu - User profile dropdown menu
 *
 * Features:
 * - Avatar with initials
 * - Dropdown menu with custom actions
 * - Separators
 *
 * @author Lorenzo DM
 * @since 0.2.0
 */
export default function ProfileMenu({ initials = "U", title, subtitle, items = [] }) {
    const [isOpen, setIsOpen] = useState(false);
    const menuRef = useRef(null);

    // Close menu when clicking outside
    useEffect(() => {
        function handleClickOutside(event) {
            if (menuRef.current && !menuRef.current.contains(event.target)) {
                setIsOpen(false);
            }
        }

        document.addEventListener("mousedown", handleClickOutside);
        return () => document.removeEventListener("mousedown", handleClickOutside);
    }, []);

    const handleItemClick = (item) => {
        if (item.onClick) {
            item.onClick();
        }
        setIsOpen(false);
    };

    return (
        <div className="profile-menu" ref={menuRef}>
            {/* Avatar Button */}
            <button
                className="profile-avatar"
                onClick={() => setIsOpen(!isOpen)}
                title={title}
            >
                {initials}
            </button>

            {/* Dropdown Menu */}
            {isOpen && (
                <div className="profile-dropdown">
                    {/* Header */}
                    <div className="profile-dropdown-header">
                        <div className="profile-dropdown-avatar">{initials}</div>
                        <div className="profile-dropdown-info">
                            <div className="profile-dropdown-title">{title}</div>
                            {subtitle && <div className="profile-dropdown-subtitle">{subtitle}</div>}
                        </div>
                    </div>

                    <hr className="dropdown-divider" />

                    {/* Items */}
                    <div className="profile-dropdown-items">
                        {items.map((item, index) => {
                            if (item.type === "sep") {
                                return <hr key={index} className="dropdown-divider" />;
                            }

                            return (
                                <button
                                    key={item.id || index}
                                    className="profile-dropdown-item"
                                    onClick={() => handleItemClick(item)}
                                >
                                    {item.icon && <i className={`bi ${item.icon} me-2`}></i>}
                                    {item.label}
                                </button>
                            );
                        })}
                    </div>
                </div>
            )}
        </div>
    );
}
