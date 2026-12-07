import { type Control, Controller, type FieldValues, type Path } from "react-hook-form"
import { useTranslation } from "react-i18next"
import { fieldMessage } from "@/utils/errors"
import { type InputProps, TextInput } from "./TextInput"

interface FormFieldProps<T extends FieldValues> extends Omit<InputProps, "value" | "onChangeText"> {
  control: Control<T>
  name: Path<T>
}

/** TextInput bound to react-hook-form; errors (zod or API codes) are translated. */
export function FormField<T extends FieldValues>({ control, name, ...props }: FormFieldProps<T>) {
  const { t } = useTranslation()
  return (
    <Controller
      control={control}
      name={name}
      render={({ field, fieldState }) => (
        <TextInput
          value={field.value ?? ""}
          onChangeText={field.onChange}
          onBlur={field.onBlur}
          error={fieldState.error?.message ? fieldMessage(fieldState.error.message, t) : undefined}
          {...props}
        />
      )}
    />
  )
}
