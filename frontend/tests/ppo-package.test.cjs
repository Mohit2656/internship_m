const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');
const React = require('react');
const ts = require('typescript');
const { renderToStaticMarkup } = require('react-dom/server');

function load(relativePath, mocks = {}) {
  const filename = path.join(__dirname, '..', relativePath);
  const code = ts.transpileModule(fs.readFileSync(filename, 'utf8'), {
    compilerOptions: { module: ts.ModuleKind.CommonJS, jsx: ts.JsxEmit.ReactJSX, target: ts.ScriptTarget.ES2022 },
  }).outputText;
  const loaded = { exports: {} };
  vm.runInNewContext(code, {
    module: loaded,
    exports: loaded.exports,
    require: id => (id in mocks ? mocks[id] : id === 'react/jsx-runtime' ? require('react/jsx-runtime') : id === 'react' ? React : require(id)),
    console,
  }, { filename });
  return loaded.exports;
}

function elements(tree) {
  return !tree || typeof tree !== 'object' ? [] : [tree, ...React.Children.toArray(tree.props?.children).flatMap(elements)];
}

const internship = load('lib/internship-details.ts');

test('PPO package field appears only when Yes is selected, requires positive value, clears on No, and displays in view', () => {
  const state = [];
  let cursor = 0;
  let submitted = null;

  const { InternshipDetailsForm } = load('components/InternshipDetailsForm.tsx', {
    react: {
      useState(initial) {
        const idx = cursor++;
        if (!(idx in state)) state[idx] = initial;
        return [state[idx], next => { state[idx] = typeof next === 'function' ? next(state[idx]) : next; }];
      },
    },
    '@/lib/internship-details': internship,
    '@/components/OpenStreetMapWorkplacePicker': { OpenStreetMapWorkplacePicker: () => null },
  });

  const render = () => {
    cursor = 0;
    return InternshipDetailsForm({
      initial: { ...internship.emptyInternshipDetails, internshipMode: 'ONLINE', startDate: '2026-11-01', endDate: '2026-12-30' },
      saving: false,
      fieldErrors: {},
      onSubmit: data => { submitted = data; },
    });
  };

  let tree = render();
  assert.doesNotMatch(renderToStaticMarkup(tree), /PPO Annual Package/);

  const radios = elements(tree).filter(n => n.type === 'input' && n.props?.name === 'employment');
  const yesRadio = radios.find(n => n.props.value === 'true');
  const noRadio = radios.find(n => n.props.value === 'false');

  yesRadio.props.onChange({ target: { value: 'true' } });
  tree = render();
  const htmlWhenYes = renderToStaticMarkup(tree);
  assert.match(htmlWhenYes, /PPO Annual Package \/ CTC \(₹\)/);
  assert.match(htmlWhenYes, /Please enter your offered PPO annual package amount in INR/);

  tree.props.onSubmit({ preventDefault() {} });
  assert.equal(submitted, null);

  const ppoInput = elements(tree).find(n => n.type === 'input' && String(n.props?.placeholder || '').includes('12 LPA'));
  assert.ok(ppoInput);
  ppoInput.props.onChange({ target: { value: '1200000' } });
  tree = render();
  assert.match(renderToStaticMarkup(tree), /Entered package: ₹12\.00 LPA/);

  tree.props.onSubmit({ preventDefault() {} });
  assert.equal(submitted.fullTimeEmploymentOffered, 'true');
  assert.equal(submitted.ppoPackage, '1200000');

  noRadio.props.onChange({ target: { value: 'false' } });
  tree = render();
  assert.doesNotMatch(renderToStaticMarkup(tree), /PPO Annual Package/);
  submitted = null;
  tree.props.onSubmit({ preventDefault() {} });
  assert.equal(submitted.fullTimeEmploymentOffered, 'false');
  assert.equal(submitted.ppoPackage, '');

  const { InternshipDetailsView } = load('components/InternshipDetailsView.tsx', {
    '@/components/LastStudentUpdate': { LastStudentUpdate: () => null },
    '@/components/LoadingSpinner': { LoadingSpinner: () => null },
    '@/lib/api': { api: {} },
  });
  const viewHtml = renderToStaticMarkup(React.createElement(InternshipDetailsView, {
    details: {
      id: 1,
      onboardingId: 1,
      internshipNumber: 1,
      fullTimeEmploymentOffered: true,
      ppoPackage: 1200000,
      createdAt: '2026-11-01T00:00:00Z',
      updatedAt: '2026-11-01T00:00:00Z',
    },
  }));
  assert.match(viewHtml, /PPO Annual Package \(CTC\)/);
  assert.match(viewHtml, /₹12,00,000 \(₹12\.00 LPA\)/);
});
