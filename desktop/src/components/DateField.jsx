import DatePicker from "react-datepicker";
import "react-datepicker/dist/react-datepicker.css";
import { useTranslation } from "react-i18next";
import { languageCode } from "../languages.js";
import { DATE_LOCALES } from "../utils/date-locales.js";

function DatePopup({ className, children }) {
    const { t } = useTranslation();
    return <div className={className} role="dialog" aria-modal="true" aria-label={t("Choose a date")}>{children}</div>;
}

/**
 * A date to type or to pick, which can be cleared. The library speaks English and knows no dark theme: its words and
 * the names of days and months come from here, its colours from planning.css.
 */
export default function DateField(props) {
    const { t, i18n } = useTranslation();
    return (
        <DatePicker
            locale={DATE_LOCALES[languageCode(i18n.language)]}
            dateFormat={props.showTimeSelect ? "dd/MM/yyyy HH:mm" : "dd/MM/yyyy"}
            timeFormat="HH:mm"
            timeCaption={t("Time")}
            isClearable
            ariaLabelClose={t("Clear date")}
            clearButtonTitle={t("Clear date")}
            previousMonthButtonLabel={t("Previous month")}
            nextMonthButtonLabel={t("Next month")}
            previousMonthAriaLabel={t("Previous month")}
            nextMonthAriaLabel={t("Next month")}
            monthAriaLabelPrefix=""
            chooseDayAriaLabelPrefix=""
            disabledDayAriaLabelPrefix=""
            calendarContainer={DatePopup}
            showPopperArrow={false}
            {...props}
        />
    );
}
