import languageDetection from '@vscode/vscode-languagedetection';
import modelUrl from '@vscode/vscode-languagedetection/model/model.json?url';
import weightsUrl from '@vscode/vscode-languagedetection/model/group1-shard1of1.bin?url';

const { ModelOperations } = languageDetection;
const model = new ModelOperations({
  modelJsonLoaderFunc: async () => (await readModelAsset(modelUrl)).json(),
  weightsLoaderFunc: async () => (await readModelAsset(weightsUrl)).arrayBuffer(),
  maxContentSize: 4096
});
let lastDetection = Promise.resolve();

async function readModelAsset(url) {
  const response = await fetch(url);
  if (!response.ok) throw new Error('Code language model asset unavailable');
  return response;
}

export function detectCodeLanguages(codeText) {
  // Mehrere eingefügte Blöcke teilen sich dieselbe Modellinitialisierung.
  const detection = lastDetection.then(() => model.runModel(codeText));
  lastDetection = detection.catch(() => {});
  return detection;
}
