const baseUrl = 'https://appassets.androidplatform.net/assets/viewer/libs/occt-import-js/';

importScripts (baseUrl + 'occt-import-js.js');

onmessage = async function (ev)
{
	let modulOverrides = {
		locateFile: function (path) {
			return baseUrl + path;
		}
	};
	let occt = await occtimportjs (modulOverrides);
	let result = occt.ReadFile (ev.data.format, ev.data.buffer, ev.data.params);
	postMessage (result);
};
