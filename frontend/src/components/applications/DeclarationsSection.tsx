import { Card } from '../ui';
import { ChoiceRow } from './FormControls';
import { declarationId, type DeclarationCopy, type SectionProps } from './detailsForm';

export function DeclarationsSection({ form, set, errors, defs }: SectionProps & { defs: DeclarationCopy[] }) {
  return (
    <Card aria-labelledby="decl-h">
      <h2 id="decl-h">5. Declarations</h2>
      <fieldset className="m-0 border-0 p-0">
        <legend className="mb-1.5 p-0 font-bold">Please confirm each statement is true</legend>
        {defs.map((d, i) => {
          const id = declarationId(i);
          return (
            <ChoiceRow
              key={d.declarationType}
              id={id}
              type="checkbox"
              checked={form.declarations[d.declarationType] === true}
              onChange={(checked) => set({ declarations: { ...form.declarations, [d.declarationType]: checked } })}
              error={errors[id]}
            >
              {d.text}
            </ChoiceRow>
          );
        })}
      </fieldset>
    </Card>
  );
}
